package com.sana.health.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfWriter;
import com.sana.health.dto.ClinicalDtos.LabResultDto;
import com.sana.health.dto.PlatformDtos.CreateLabOrderRequest;
import com.sana.health.dto.PlatformDtos.LabOrderDto;
import com.sana.health.dto.PlatformDtos.LabTestDto;
import com.sana.health.entity.*;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.*;
import com.sana.health.service.pdf.QrCodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class LabService {

    private final LabTestCatalogRepository catalogRepository;
    private final LabOrderRepository orderRepository;
    private final LabResultRepository labResultRepository;
    private final ClinicRepository clinicRepository;
    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PaymentCardRepository paymentCardRepository;
    private final WalletService walletService;
    private final QueueRealtimeService queueRealtimeService;
    private final QrCodeGenerator qrCodeGenerator;
    private final SanaMapper mapper;
    private final String publicUrl;

    public LabService(
        LabTestCatalogRepository catalogRepository,
        LabOrderRepository orderRepository,
        LabResultRepository labResultRepository,
        ClinicRepository clinicRepository,
        UserRepository userRepository,
        MedicalRecordRepository medicalRecordRepository,
        PaymentCardRepository paymentCardRepository,
        WalletService walletService,
        QueueRealtimeService queueRealtimeService,
        QrCodeGenerator qrCodeGenerator,
        SanaMapper mapper,
        @Value("${app.public-url:http://localhost:8080}") String publicUrl
    ) {
        this.catalogRepository = catalogRepository;
        this.orderRepository = orderRepository;
        this.labResultRepository = labResultRepository;
        this.clinicRepository = clinicRepository;
        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.paymentCardRepository = paymentCardRepository;
        this.walletService = walletService;
        this.queueRealtimeService = queueRealtimeService;
        this.qrCodeGenerator = qrCodeGenerator;
        this.mapper = mapper;
        this.publicUrl = publicUrl.endsWith("/") ? publicUrl.substring(0, publicUrl.length() - 1) : publicUrl;
    }

    public List<LabTestDto> listCatalog(String category, String query) {
        List<LabTestCatalog> items = (category != null && !category.isBlank() && !"ALL".equalsIgnoreCase(category))
            ? catalogRepository.findByCategoryIgnoreCaseOrderByNameAsc(category.trim())
            : catalogRepository.findAllByOrderByCategoryAscNameAsc();

        if (query != null && !query.isBlank()) {
            String q = query.trim().toLowerCase(Locale.ROOT);
            items = items.stream()
                .filter(t -> t.getName().toLowerCase(Locale.ROOT).contains(q)
                    || (t.getDescription() != null && t.getDescription().toLowerCase(Locale.ROOT).contains(q))
                    || t.getCategory().toLowerCase(Locale.ROOT).contains(q))
                .toList();
        }
        return items.stream().map(this::toCatalogDto).toList();
    }

    @Transactional
    public LabOrderDto orderLabTest(Long patientId, CreateLabOrderRequest req) {
        User patient = userRepository.findById(patientId)
            .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));
        LabTestCatalog test = catalogRepository.findById(req.labTestId())
            .orElseThrow(() -> new ResourceNotFoundException("Анализ не найден в каталоге."));

        String city = (req.city() != null && !req.city().isBlank()) ? req.city().trim() : patient.getCity();
        Clinic clinic = null;
        if (req.clinicId() != null) {
            clinic = clinicRepository.findById(req.clinicId())
                .orElseThrow(() -> new ResourceNotFoundException("Клиника не найдена."));
            city = clinic.getCity();
        } else {
            List<Clinic> paidInCity = clinicRepository.findByCityIgnoreCaseAndTypeOrderByRatingDesc(city, ClinicType.PAID);
            if (!paidInCity.isEmpty()) {
                clinic = paidInCity.get(0);
            }
        }

        String code = "SANA-LAB-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);

        // Pay with linked bank card OR Sana Balance (throws 400 if insufficient funds, 403 if foreign card)
        String paymentDesc;
        if (req.cardId() != null) {
            PaymentCard card = paymentCardRepository.findById(req.cardId())
                .orElseThrow(() -> new ResourceNotFoundException("Выбранная банковская карта не найдена."));
            if (!card.getUser().getId().equals(patientId)) {
                throw new AccessDeniedException("Нельзя оплачивать чужой картой.");
            }
            paymentDesc = "картой " + card.getBrand() + " •••• " + card.getLast4();
        } else {
            walletService.holdPayment(
                patientId,
                test.getPrice(),
                "Оплата анализа: " + test.getName() + (clinic != null ? " (" + clinic.getName() + ")" : ""),
                code
            );
            paymentDesc = "с баланса Sana";
        }

        LabOrder order = new LabOrder();
        order.setPatient(patient);
        order.setClinic(clinic);
        order.setLabTest(test);
        order.setCity(city);
        order.setPrice(test.getPrice());
        order.setStatus("ORDERED");
        order.setPaymentStatus("HELD");
        order.setVerificationCode(code);
        order.setScheduledDate(req.scheduledDate() != null ? req.scheduledDate() : LocalDate.now().plusDays(1));
        LabOrder saved = orderRepository.save(order);

        queueRealtimeService.notifyUser(
            patient,
            "Заказ анализа оформлен",
            "Анализ «" + test.getName() + "» оплачен " + paymentDesc + " (" + test.getPrice() + " ₸). Дата: " + saved.getScheduledDate(),
            "LAB_ORDERED"
        );

        return toOrderDto(saved);
    }

    public List<LabOrderDto> getMyOrders(Long patientId) {
        return orderRepository.findByPatientIdOrderByCreatedAtDesc(patientId)
            .stream().map(this::toOrderDto).toList();
    }

    @Transactional
    public LabOrderDto cancelOrder(Long orderId, Long requesterId, Role role) {
        LabOrder order = orderRepository.findById(orderId)
            .orElseThrow(() -> new ResourceNotFoundException("Заказ анализа не найден."));
        if (role == Role.PATIENT && !order.getPatient().getId().equals(requesterId)) {
            throw new AccessDeniedException("Вы можете отменять только свои заказы.");
        }
        if ("CANCELLED".equals(order.getStatus())) {
            throw new BadRequestException("Заказ уже отменён.");
        }
        order.setStatus("CANCELLED");
        if ("HELD".equals(order.getPaymentStatus())) {
            walletService.refund(
                order.getPatient().getId(),
                order.getPrice(),
                "Возврат за отмену анализа: " + order.getLabTest().getName(),
                order.getVerificationCode()
            );
            order.setPaymentStatus("REFUNDED");
        }
        return toOrderDto(orderRepository.save(order));
    }

    public List<LabResultDto> getMyResults(Long patientId) {
        MedicalRecord mr = medicalRecordRepository.findByPatientId(patientId)
            .orElse(null);
        if (mr == null) return List.of();
        return labResultRepository.findByMedicalRecordIdOrderByPerformedAtDesc(mr.getId())
            .stream().map(mapper::toLabResultDto).toList();
    }

    public byte[] generateLabResultPdf(Long resultId, Long requesterId, Role role) {
        LabResult lab = labResultRepository.findById(resultId)
            .orElseThrow(() -> new ResourceNotFoundException("Результат анализа не найден."));
        Long ownerId = lab.getMedicalRecord().getPatient().getId();
        if (role == Role.PATIENT && !ownerId.equals(requesterId)) {
            throw new AccessDeniedException("Доступ к чужим анализам запрещён.");
        }

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A4, 48, 48, 48, 48);
            PdfWriter.getInstance(doc, out);
            doc.open();

            BaseFont bf;
            try {
                bf = BaseFont.createFont("/System/Library/Fonts/Supplemental/Arial.ttf", BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
            } catch (Exception ex) {
                bf = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.WINANSI, BaseFont.NOT_EMBEDDED);
            }
            Font titleFont = new Font(bf, 18, Font.BOLD, new Color(13, 148, 136));
            Font headFont = new Font(bf, 12, Font.BOLD, new Color(15, 23, 42));
            Font bodyFont = new Font(bf, 11, Font.NORMAL, new Color(51, 65, 85));

            doc.add(new Paragraph("SANA — УМНАЯ КЛИНИКА", titleFont));
            doc.add(new Paragraph("Официальный протокол лабораторного исследования", headFont));
            doc.add(new Paragraph(" "));

            User patient = lab.getMedicalRecord().getPatient();
            doc.add(new Paragraph("Пациент: " + patient.getFullName(), bodyFont));
            if (patient.getIin() != null) {
                doc.add(new Paragraph("ИИН: " + patient.getIin(), bodyFont));
            }
            doc.add(new Paragraph("Дата исследования: " + lab.getPerformedAt(), bodyFont));
            doc.add(new Paragraph("Категория: " + lab.getCategory(), bodyFont));
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Показатель: " + lab.getTestName(), headFont));
            doc.add(new Paragraph("Результат: " + lab.getResultValue() + (lab.getUnit() != null ? " " + lab.getUnit() : ""), headFont));
            doc.add(new Paragraph("Референсный интервал: " + (lab.getReferenceRange() != null ? lab.getReferenceRange() : "—"), bodyFont));
            doc.add(new Paragraph("Статус: " + lab.getStatus(), bodyFont));
            doc.add(new Paragraph("Лаборатория / врач: " + (lab.getDoctorName() != null ? lab.getDoctorName() : "Sana Lab"), bodyFont));

            String code = lab.getVerificationCode() != null ? lab.getVerificationCode() : ("SANA-LAB-RES-" + lab.getId());
            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Код QR-верификации: " + code, bodyFont));

            byte[] qrPng = qrCodeGenerator.generatePng(publicUrl + "/verify/" + code, 150);
            Image qrImg = Image.getInstance(qrPng);
            qrImg.setAlignment(Element.ALIGN_LEFT);
            qrImg.scaleToFit(120, 120);
            doc.add(qrImg);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Ошибка генерации PDF анализа", e);
        }
    }

    public LabTestDto toCatalogDto(LabTestCatalog t) {
        return new LabTestDto(
            t.getId(), t.getCode(), t.getCategory(), t.getName(),
            t.getPrice(), t.getTurnaroundTime(), t.getPreparation(), t.getDescription()
        );
    }

    public LabOrderDto toOrderDto(LabOrder o) {
        return new LabOrderDto(
            o.getId(),
            o.getLabTest().getId(),
            o.getLabTest().getCode(),
            o.getLabTest().getName(),
            o.getLabTest().getCategory(),
            o.getClinic() != null ? o.getClinic().getId() : null,
            o.getClinic() != null ? o.getClinic().getName() : "Лаборатория Sana",
            o.getCity(),
            o.getPrice(),
            o.getStatus(),
            o.getPaymentStatus(),
            o.getVerificationCode(),
            o.getScheduledDate(),
            o.getCreatedAt()
        );
    }
}
