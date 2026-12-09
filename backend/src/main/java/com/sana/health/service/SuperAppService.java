package com.sana.health.service;

import com.sana.health.dto.SuperAppDtos.*;
import com.sana.health.entity.*;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class SuperAppService {

    private final PaymentCardRepository cardRepository;
    private final HealthMetricRepository metricRepository;
    private final HomeVisitRepository homeVisitRepository;
    private final MedicationReminderRepository medicationRepository;
    private final DoctorReviewRepository reviewRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final UserRepository userRepository;
    private final WalletService walletService;
    private final QueueRealtimeService queueRealtimeService;

    public SuperAppService(
        PaymentCardRepository cardRepository,
        HealthMetricRepository metricRepository,
        HomeVisitRepository homeVisitRepository,
        MedicationReminderRepository medicationRepository,
        DoctorReviewRepository reviewRepository,
        DoctorProfileRepository doctorProfileRepository,
        MedicalRecordRepository medicalRecordRepository,
        UserRepository userRepository,
        WalletService walletService,
        QueueRealtimeService queueRealtimeService
    ) {
        this.cardRepository = cardRepository;
        this.metricRepository = metricRepository;
        this.homeVisitRepository = homeVisitRepository;
        this.medicationRepository = medicationRepository;
        this.reviewRepository = reviewRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.userRepository = userRepository;
        this.walletService = walletService;
        this.queueRealtimeService = queueRealtimeService;
    }

    // =========================================================================
    // 1. BANK CARDS (PCI-DSS safe: Luhn check, stores ONLY brand + last4)
    // =========================================================================

    public List<PaymentCardDto> listMyCards(Long userId) {
        return cardRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId)
            .stream().map(this::toCardDto).toList();
    }

    @Transactional
    public PaymentCardDto addCard(Long userId, AddCardRequest req) {
        String digits = req.cardNumber().replaceAll("\\D", "");
        if (digits.length() < 16 || digits.length() > 19) {
            throw new BadRequestException("Номер банковской карты должен содержать 16 цифр.");
        }
        if (!isValidLuhn(digits)) {
            throw new BadRequestException("Неверный номер карты (не пройдена проверка алгоритмом Луна).");
        }
        YearMonth exp = YearMonth.of(req.expiryYear(), req.expiryMonth());
        if (exp.isBefore(YearMonth.now())) {
            throw new BadRequestException("Срок действия карты истёк.");
        }

        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));

        String brand = detectCardBrand(digits, req.bankName());
        String last4 = digits.substring(digits.length() - 4);
        List<PaymentCard> existing = cardRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId);
        boolean makeDefault = existing.isEmpty();

        PaymentCard saved = cardRepository.save(new PaymentCard(
            user, brand, last4, req.cardHolder().trim().toUpperCase(Locale.ROOT),
            req.expiryMonth(), req.expiryYear(), makeDefault
        ));
        return toCardDto(saved);
    }

    @Transactional
    public void deleteCard(Long userId, Long cardId) {
        PaymentCard card = cardRepository.findById(cardId)
            .orElseThrow(() -> new ResourceNotFoundException("Карта не найдена."));
        if (!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Нет доступа к чужой банковской карте.");
        }
        cardRepository.delete(card);
    }

    @Transactional
    public PaymentCardDto setDefaultCard(Long userId, Long cardId) {
        List<PaymentCard> cards = cardRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId);
        PaymentCard target = null;
        for (PaymentCard c : cards) {
            boolean match = c.getId().equals(cardId);
            c.setDefault(match);
            if (match) target = c;
        }
        if (target == null) {
            throw new ResourceNotFoundException("Карта не найдена.");
        }
        cardRepository.saveAll(cards);
        return toCardDto(target);
    }

    public PaymentCard requireOwnedCard(Long userId, Long cardId) {
        PaymentCard card = cardRepository.findById(cardId)
            .orElseThrow(() -> new ResourceNotFoundException("Выбранная банковская карта не найдена."));
        if (!card.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Нельзя оплачивать чужой картой.");
        }
        return card;
    }

    public static boolean isValidLuhn(String digits) {
        int sum = 0;
        boolean alternate = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (alternate) {
                n *= 2;
                if (n > 9) n -= 9;
            }
            sum += n;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }

    private String detectCardBrand(String digits, String hint) {
        if (hint != null && !hint.isBlank()) {
            String h = hint.trim().toUpperCase(Locale.ROOT);
            if (List.of("KASPI", "HALYK", "FREEDOM", "JUSAN", "VISA", "MASTERCARD").contains(h)) {
                return h;
            }
        }
        if (digits.startsWith("4400") || digits.startsWith("5169")) return "KASPI";
        if (digits.startsWith("4003") || digits.startsWith("4405")) return "HALYK";
        if (digits.startsWith("5275")) return "FREEDOM";
        if (digits.startsWith("4")) return "VISA";
        if (digits.startsWith("5") || digits.startsWith("2")) return "MASTERCARD";
        return "VISA";
    }

    // =========================================================================
    // 2. HEALTH DIARY (DamuMed + Apple Health trend metrics)
    // =========================================================================

    @Transactional
    public List<HealthMetricDto> getMyMetrics(Long userId) {
        List<HealthMetric> list = metricRepository.findByUserIdOrderByRecordedAtDesc(userId);
        if (list.isEmpty()) {
            seedStarterMetrics(userId);
            list = metricRepository.findByUserIdOrderByRecordedAtDesc(userId);
        }
        return list.stream().map(this::toMetricDto).toList();
    }

    @Transactional
    public HealthMetricDto addMetric(Long userId, CreateHealthMetricRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        String type = req.metricType().trim().toUpperCase(Locale.ROOT);
        String unit = switch (type) {
            case "BP" -> "мм рт.ст.";
            case "PULSE" -> "уд/мин";
            case "TEMP" -> "°C";
            case "GLUCOSE" -> "ммоль/л";
            case "WEIGHT" -> "кг";
            default -> throw new BadRequestException("Неизвестный тип показателя: " + type);
        };
        if ("BP".equals(type) && (req.valueSecondary() == null || req.valueSecondary() <= 30)) {
            throw new BadRequestException("Для давления укажите оба значения (верхнее и нижнее, например 120 и 80).");
        }
        HealthMetric saved = metricRepository.save(new HealthMetric(
            user, type, req.valuePrimary(), req.valueSecondary(), unit,
            req.note() != null ? req.note().trim() : null, Instant.now()
        ));
        return toMetricDto(saved);
    }

    private void seedStarterMetrics(Long userId) {
        userRepository.findById(userId).ifPresent(user -> {
            Instant now = Instant.now();
            metricRepository.saveAll(List.of(
                new HealthMetric(user, "BP", 122, 80.0, "мм рт.ст.", "Утренний замер", now.minus(6, ChronoUnit.DAYS)),
                new HealthMetric(user, "BP", 118, 76.0, "мм рт.ст.", "После прогулки", now.minus(4, ChronoUnit.DAYS)),
                new HealthMetric(user, "BP", 124, 82.0, "мм рт.ст.", "Вечером после работы", now.minus(2, ChronoUnit.DAYS)),
                new HealthMetric(user, "BP", 119, 78.0, "мм рт.ст.", "В покое", now.minus(4, ChronoUnit.HOURS)),
                new HealthMetric(user, "PULSE", 74, null, "уд/мин", "Утром", now.minus(5, ChronoUnit.DAYS)),
                new HealthMetric(user, "PULSE", 70, null, "уд/мин", "В покое", now.minus(3, ChronoUnit.DAYS)),
                new HealthMetric(user, "PULSE", 76, null, "уд/мин", "Днём", now.minus(1, ChronoUnit.DAYS)),
                new HealthMetric(user, "PULSE", 72, null, "уд/мин", "В покое", now.minus(2, ChronoUnit.HOURS)),
                new HealthMetric(user, "TEMP", 36.6, null, "°C", "Норма", now.minus(2, ChronoUnit.DAYS)),
                new HealthMetric(user, "TEMP", 36.7, null, "°C", "Утром", now.minus(5, ChronoUnit.HOURS)),
                new HealthMetric(user, "GLUCOSE", 5.1, null, "ммоль/л", "Натощак", now.minus(3, ChronoUnit.DAYS)),
                new HealthMetric(user, "WEIGHT", 73.5, null, "кг", "Утреннее взвешивание", now.minus(1, ChronoUnit.DAYS))
            ));
        });
    }

    // =========================================================================
    // 3. HOME VISIT (Doctor / Mobile Nurse to Home — DamuMed + Invivo)
    // =========================================================================

    @Transactional
    public HomeVisitDto createHomeVisit(Long patientId, CreateHomeVisitRequest req) {
        User patient = userRepository.findById(patientId)
            .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));

        String type = req.serviceType().trim().toUpperCase(Locale.ROOT);
        record Svc(String title, int price) {}
        Svc svc = switch (type) {
            case "THERAPIST" -> new Svc("Вызов терапевта на дом", 15000);
            case "PEDIATRICIAN" -> new Svc("Вызов педиатра на дом", 14000);
            case "NURSE_LAB" -> new Svc("Выезд медсестры (забор анализов на дому)", 6500);
            case "NURSE_IV" -> new Svc("Медсестра на дом (капельница / укол)", 8000);
            default -> throw new BadRequestException("Неизвестный тип вызова на дом: " + type);
        };

        String payLabel;
        if (req.cardId() != null) {
            PaymentCard card = requireOwnedCard(patientId, req.cardId());
            payLabel = card.getBrand() + " •••• " + card.getLast4();
        } else if (req.payWithWallet()) {
            walletService.holdPayment(patientId, svc.price(), "Вызов на дом: " + svc.title(), "HV-" + System.currentTimeMillis());
            payLabel = "Баланс Sana";
        } else {
            throw new BadRequestException("Выберите привязанную банковскую карту или баланс Sana для оплаты.");
        }

        HomeVisitRequest hv = new HomeVisitRequest();
        hv.setPatient(patient);
        hv.setServiceType(type);
        hv.setServiceTitle(svc.title());
        hv.setCity(req.city().trim());
        hv.setAddress(req.address().trim());
        hv.setSymptoms(req.symptoms() != null ? req.symptoms().trim() : "");
        hv.setPrice(svc.price());
        hv.setStatus("DISPATCHED");
        hv.setPaymentMethodLabel(payLabel);
        hv.setPaymentStatus("HELD");
        HomeVisitRequest saved = homeVisitRepository.save(hv);

        queueRealtimeService.notifyUser(
            patient,
            "Бригада назначена",
            svc.title() + " по адресу " + saved.getAddress() + " (" + payLabel + "). Ожидаемое время прибытия: 40–60 мин.",
            "HOME_VISIT_DISPATCHED"
        );
        return toHomeVisitDto(saved);
    }

    public List<HomeVisitDto> myHomeVisits(Long patientId) {
        return homeVisitRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
            .stream().map(this::toHomeVisitDto).toList();
    }

    @Transactional
    public HomeVisitDto cancelHomeVisit(Long visitId, Long patientId) {
        HomeVisitRequest hv = homeVisitRepository.findById(visitId)
            .orElseThrow(() -> new ResourceNotFoundException("Вызов не найден."));
        if (!hv.getPatient().getId().equals(patientId)) {
            throw new AccessDeniedException("Вы можете отменять только свои вызовы.");
        }
        hv.setStatus("CANCELLED");
        if ("HELD".equals(hv.getPaymentStatus())) {
            if ("Баланс Sana".equals(hv.getPaymentMethodLabel())) {
                walletService.refund(patientId, hv.getPrice(), "Возврат за отмену вызова на дом #" + hv.getId(), "HV-REFUND-" + hv.getId());
            }
            hv.setPaymentStatus("REFUNDED");
        }
        return toHomeVisitDto(homeVisitRepository.save(hv));
    }

    // =========================================================================
    // 4. MEDICATION PILLBOX (Daily Medication Tracker)
    // =========================================================================

    @Transactional
    public List<MedicationReminderDto> getMyPillbox(Long userId) {
        List<MedicationReminder> list = medicationRepository.findByUserIdOrderByScheduledTimeAsc(userId);
        if (list.isEmpty()) {
            userRepository.findById(userId).ifPresent(u -> medicationRepository.saveAll(List.of(
                new MedicationReminder(u, "Витамин D3 (Холекальциферол)", "2000 МЕ · после завтрака", "MORNING", "09:00", true),
                new MedicationReminder(u, "Магний B6 Форте", "1 таблетка · во время обеда", "AFTERNOON", "14:00", false),
                new MedicationReminder(u, "Азитромицин 500 мг (курс 3 дня)", "1 капсула · за 1 час до ужина", "EVENING", "19:30", false)
            )));
            list = medicationRepository.findByUserIdOrderByScheduledTimeAsc(userId);
        }
        return list.stream().map(this::toMedDto).toList();
    }

    @Transactional
    public MedicationReminderDto addMedication(Long userId, CreateMedicationRequest req) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        MedicationReminder saved = medicationRepository.save(new MedicationReminder(
            u, req.medicationName().trim(), req.dosage().trim(),
            req.timeOfDay().trim().toUpperCase(Locale.ROOT), req.scheduledTime().trim(), false
        ));
        return toMedDto(saved);
    }

    @Transactional
    public MedicationReminderDto toggleMedication(Long userId, Long id) {
        MedicationReminder m = medicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Препарат не найден."));
        if (!m.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Нет доступа.");
        }
        m.setTakenToday(!m.isTakenToday());
        return toMedDto(medicationRepository.save(m));
    }

    @Transactional
    public void deleteMedication(Long userId, Long id) {
        MedicationReminder m = medicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Препарат не найден."));
        if (!m.getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Нет доступа.");
        }
        medicationRepository.delete(m);
    }

    // =========================================================================
    // 5. PHARMACY SEARCH WITH LIVE ALLERGY GUARD (103.kz + Sana Allergy Guard!)
    // =========================================================================

    public List<PharmacyOfferDto> searchPharmacy(String city, String query, Long optionalUserId) {
        String c = (city != null && !city.isBlank()) ? city.trim() : "Алматы";
        List<String> patientAllergens = List.of();
        if (optionalUserId != null) {
            patientAllergens = medicalRecordRepository.findByPatientId(optionalUserId)
                .map(mr -> mr.getAllergies().stream()
                    .map(a -> (a.getSubstance() + " " + a.getActiveIngredient()).toLowerCase(Locale.ROOT))
                    .toList())
                .orElse(List.of());
        }

        record MedItem(String id, String name, String active, String cat, String pharmacy, String addr, int price, String alt) {}
        List<MedItem> catalog = List.of(
            new MedItem("ph-1", "Амоксиклав 875/125 мг №14", "Amoxicillin / Penicillin", "Антибиотики", "Europharma", "пр. Центральный, 24", 4650, "Азитромицин 500 мг (макролид)"),
            new MedItem("ph-2", "Азитромицин 500 мг №3", "Azithromycin", "Антибиотики", "Биосфера", "ул. Абая, 58", 1890, null),
            new MedItem("ph-3", "Аспирин Кардио 100 мг №28", "Acetylsalicylic acid / Aspirin", "Кардиология / НПВС", "АптекаПлюс", "пр. Достык, 14", 2450, "Парацетамол 500 мг (по согласованию)"),
            new MedItem("ph-4", "Парацетамол 500 мг №20", "Paracetamol", "Жаропонижающие", "Садыхан", "ул. Толе би, 81", 620, null),
            new MedItem("ph-5", "Ибупрофен Форте 400 мг №20", "Ibuprofen / NSAID", "Обезболивающие / НПВС", "Europharma", "пр. Центральный, 24", 1350, "Парацетамол 500 мг"),
            new MedItem("ph-6", "Витамин D3 Детримакс 2000 МЕ №60", "Cholecalciferol", "Витамины", "Гиппократ", "пр. Жамбыла, 33", 5890, null),
            new MedItem("ph-7", "Феррум Лек 100 мг №30 (Железо)", "Iron polymaltose", "Анемия / Ферритин", "Биосфера", "ул. Абая, 58", 4120, null),
            new MedItem("ph-8", "Эриус 5 мг №10 (от аллергии)", "Desloratadine", "Антигистаминные", "Садыхан", "ул. Толе би, 81", 3490, null),
            new MedItem("ph-9", "Магний B6 Форте №40", "Magnesium + B6", "Нервная система", "АптекаПлюс", "пр. Достык, 14", 4750, null),
            new MedItem("ph-10", "Омез 20 мг №30 (для желудка)", "Omeprazole", "ЖКТ", "Europharma", "пр. Центральный, 24", 1980, null)
        );

        String q = query != null ? query.trim().toLowerCase(Locale.ROOT) : "";
        final List<String> allergens = patientAllergens;

        return catalog.stream()
            .filter(m -> q.isBlank()
                || m.name().toLowerCase(Locale.ROOT).contains(q)
                || m.active().toLowerCase(Locale.ROOT).contains(q)
                || m.cat().toLowerCase(Locale.ROOT).contains(q)
                || m.pharmacy().toLowerCase(Locale.ROOT).contains(q))
            .map(m -> {
                String activeLower = m.active().toLowerCase(Locale.ROOT);
                boolean danger = false;
                String warning = null;
                for (String al : allergens) {
                    boolean penHit = (al.contains("пенициллин") || al.contains("penicillin") || al.contains("amoxicillin"))
                        && (activeLower.contains("penicillin") || activeLower.contains("amoxicillin"));
                    boolean aspHit = (al.contains("аспирин") || al.contains("aspirin") || al.contains("нпвс") || al.contains("salicylic"))
                        && (activeLower.contains("aspirin") || activeLower.contains("salicylic") || activeLower.contains("nsaid"));
                    if (penHit || aspHit) {
                        danger = true;
                        warning = "⚠️ ALLERGY GUARD: противопоказан по вашей медкарте!";
                        break;
                    }
                }
                return new PharmacyOfferDto(
                    m.id(), m.name(), m.active(), m.cat(), m.pharmacy() + " (" + c + ")",
                    c, "г. " + c + ", " + m.addr(), m.price(), true, danger, warning, danger ? m.alt() : null
                );
            })
            .toList();
    }

    // =========================================================================
    // 6. eDENSAULYQ HEALTH PASSPORT (Vaccinations, Sick Leaves, Donor Status)
    // =========================================================================

    public HealthPassportDto getHealthPassport(Long userId) {
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        return new HealthPassportDto(
            u.getOsmsStatus(),
            u.getAttachedClinic() + " (г. " + u.getCity() + ")",
            "Решение не выражено (можно обновить в eGov)",
            "Не состоит на диспансерном учёте",
            List.of(
                new VaccinationRecord("Гриппол Плюс (сезонная)", "Грипп A/B", "2025-10-14", "KZ-FL-88412", u.getAttachedClinic()),
                new VaccinationRecord("АДС-М (ревакцинация)", "Дифтерия, столбняк", "2022-05-20", "KZ-AD-44109", u.getAttachedClinic()),
                new VaccinationRecord("Эувакс B (курс 3 дозы)", "Вирусный гепатит B", "2019-09-11", "KZ-HB-19022", "Городская поликлиника"),
                new VaccinationRecord("БЦЖ", "Туберкулёз", "По календарю РК", "KZ-BCG-01", "Роддом РК")
            ),
            List.of(
                new SickLeaveRecord("ЭЛН-2026-049182", "12.01.2026 – 16.01.2026 (5 дней)", "Острый фарингит (J02.9)", "Др. Айгерим Нурланова", "ЗАКРЫТ", "SANA-CERT-2026B2")
            )
        );
    }

    // =========================================================================
    // 7. DOCTOR REVIEWS (iDoctor.kz style)
    // =========================================================================

    public List<DoctorReviewDto> getDoctorReviews(Long doctorId) {
        return reviewRepository.findByDoctorIdOrderByCreatedAtDesc(doctorId)
            .stream().map(this::toReviewDto).toList();
    }

    @Transactional
    public DoctorReviewDto addDoctorReview(Long doctorId, Long patientId, CreateDoctorReviewRequest req) {
        DoctorProfile doctor = doctorProfileRepository.findById(doctorId)
            .orElseThrow(() -> new ResourceNotFoundException("Врач не найден."));
        User patient = userRepository.findById(patientId)
            .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));

        DoctorReview saved = reviewRepository.save(new DoctorReview(doctor, patient, req.rating(), req.comment().trim()));

        // Recalculate doctor's rating cleanly
        int prevCount = Math.max(1, doctor.getReviewCount());
        double newAvg = ((doctor.getRating() * prevCount) + req.rating()) / (prevCount + 1);
        doctor.setReviewCount(prevCount + 1);
        doctor.setRating(Math.round(newAvg * 10.0) / 10.0);
        doctorProfileRepository.save(doctor);

        return toReviewDto(saved);
    }

    private PaymentCardDto toCardDto(PaymentCard c) {
        return new PaymentCardDto(c.getId(), c.getBrand(), c.getLast4(), c.getCardHolder(), c.getExpiryMonth(), c.getExpiryYear(), c.isDefault(), c.getCreatedAt());
    }

    private HealthMetricDto toMetricDto(HealthMetric m) {
        String status = "NORMAL";
        if ("BP".equals(m.getMetricType())) {
            if (m.getValuePrimary() >= 140 || (m.getValueSecondary() != null && m.getValueSecondary() >= 90)) status = "ELEVATED";
            else if (m.getValuePrimary() < 95) status = "LOW";
        } else if ("PULSE".equals(m.getMetricType())) {
            if (m.getValuePrimary() > 100) status = "ELEVATED";
            else if (m.getValuePrimary() < 55) status = "LOW";
        } else if ("TEMP".equals(m.getMetricType())) {
            if (m.getValuePrimary() >= 37.3) status = "ELEVATED";
            else if (m.getValuePrimary() < 35.8) status = "LOW";
        } else if ("GLUCOSE".equals(m.getMetricType())) {
            if (m.getValuePrimary() >= 6.1) status = "ELEVATED";
            else if (m.getValuePrimary() < 3.8) status = "LOW";
        }
        return new HealthMetricDto(m.getId(), m.getMetricType(), m.getValuePrimary(), m.getValueSecondary(), m.getUnit(), status, m.getNote(), m.getRecordedAt());
    }

    private HomeVisitDto toHomeVisitDto(HomeVisitRequest hv) {
        return new HomeVisitDto(
            hv.getId(), hv.getServiceType(), hv.getServiceTitle(), hv.getCity(), hv.getAddress(),
            hv.getSymptoms(), hv.getPrice(), hv.getStatus(), hv.getPaymentMethodLabel(), hv.getPaymentStatus(), hv.getCreatedAt()
        );
    }

    private MedicationReminderDto toMedDto(MedicationReminder m) {
        return new MedicationReminderDto(m.getId(), m.getMedicationName(), m.getDosage(), m.getTimeOfDay(), m.getScheduledTime(), m.isTakenToday());
    }

    private DoctorReviewDto toReviewDto(DoctorReview r) {
        return new DoctorReviewDto(r.getId(), r.getDoctor().getId(), r.getPatient().getFullName(), r.getRating(), r.getComment(), r.getCreatedAt());
    }
}
