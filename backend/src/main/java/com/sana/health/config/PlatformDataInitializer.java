package com.sana.health.config;

import com.sana.health.entity.*;
import com.sana.health.repository.*;
import com.sana.health.service.WalletService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Idempotent data initializer for cities, paid/OSMS clinics, 21 lab catalog items,
 * multi-category lab results (Blood, Urine, Stool, Saliva), regional doctors, and Sana Wallet.
 */
@Component
@Order(2)
@Profile("!test")
public class PlatformDataInitializer implements CommandLineRunner {

    private final ClinicRepository clinicRepository;
    private final LabTestCatalogRepository labTestCatalogRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final LabResultRepository labResultRepository;
    private final WalletService walletService;
    private final PasswordEncoder passwordEncoder;

    public PlatformDataInitializer(
        ClinicRepository clinicRepository,
        LabTestCatalogRepository labTestCatalogRepository,
        DoctorProfileRepository doctorProfileRepository,
        UserRepository userRepository,
        MedicalRecordRepository medicalRecordRepository,
        LabResultRepository labResultRepository,
        WalletService walletService,
        PasswordEncoder passwordEncoder
    ) {
        this.clinicRepository = clinicRepository;
        this.labTestCatalogRepository = labTestCatalogRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.labResultRepository = labResultRepository;
        this.walletService = walletService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedClinics();
        seedLabCatalog();
        linkDoctorsToCitiesAndClinics();
        enrichDemoPatient();
    }

    private void seedClinics() {
        if (clinicRepository.count() > 0) return;

        List<Clinic> clinics = List.of(
            // Алматы
            new Clinic("Sana Premium Clinic Алматы", "Алматы", ClinicType.PAID, "пр. Аль-Фараби, 77/8", 4.9, "08:00 – 21:00", "+7 (727) 310-10-01", "Многопрофильная частная клиника экспертного уровня, УЗИ, ЭКГ и приём ведущих специалистов без очередей.", true),
            new Clinic("Sana Lab & Diagnostics Алматы", "Алматы", ClinicType.PAID, "ул. Тимирязева, 42", 4.8, "07:30 – 19:00", "+7 (727) 310-10-02", "Экспресс-лаборатория анализов крови, мочи, кала, слюны и ПЦР с готовностью от 4 часов.", true),
            new Clinic("Клиника Достар Мед Алматы", "Алматы", ClinicType.PAID, "пр. Абая, 109В", 4.7, "08:00 – 20:00", "+7 (727) 310-10-03", "Семейный медицинский центр: терапия, педиатрия, кардиология, неврология и вакцинация.", true),
            new Clinic("Городская поликлиника №4 (ОСМС)", "Алматы", ClinicType.FREE_OSMS, "мкр. Таугуль, ул. Сулейменова, 26", 4.3, "08:00 – 20:00", "+7 (727) 220-04-04", "Государственная поликлиника по прикреплению ИИН в рамках пакетов ГОБМП и ОСМС.", true),

            // Астана
            new Clinic("Sana Smart Clinic Астана", "Астана", ClinicType.PAID, "пр. Мангилик Ел, 55/2", 4.9, "08:00 – 21:00", "+7 (7172) 55-10-01", "Флагманская клиника Sana на Левом берегу: цифровая диагностика, кардиоцентр и дневной стационар.", true),
            new Clinic("Олимп КДЛ — Центр Астана", "Астана", ClinicType.PAID, "ул. Достык, 18", 4.8, "07:30 – 18:30", "+7 (7172) 55-10-02", "Клинико-диагностическая лаборатория с международной сертификацией качества.", true),
            new Clinic("Медикер Премиум Астана", "Астана", ClinicType.PAID, "пр. Туран, 24", 4.7, "08:00 – 20:00", "+7 (7172) 55-10-03", "Частный медицинский центр для взрослых и детей, приём без прикрепления и направлений.", true),
            new Clinic("Городская поликлиника №9 (ОСМС)", "Астана", ClinicType.FREE_OSMS, "пр. Улы Дала, 11/1", 4.2, "08:00 – 20:00", "+7 (7172) 55-09-09", "Бесплатное обслуживание прикреплённого населения по ИИН и статусу ОСМС.", true),

            // Шымкент
            new Clinic("Sana Clinic Шымкент", "Шымкент", ClinicType.PAID, "пр. Тауке хана, 64", 4.9, "08:00 – 20:00", "+7 (7252) 44-10-01", "Современная частная клиника: терапевт, ЛОР, кардиолог, УЗИ и экспресс-анализы.", true),
            new Clinic("Invivo Lab Шымкент", "Шымкент", ClinicType.PAID, "пр. Б. Момышулы, 19", 4.8, "07:30 – 18:00", "+7 (7252) 44-10-02", "Более 500 видов лабораторных анализов без очередей с отправкой результатов в Sana.", true),
            new Clinic("MedCenter Юг Шымкент", "Шымкент", ClinicType.PAID, "ул. Байтурсынова, 82", 4.6, "08:30 – 19:30", "+7 (7252) 44-10-03", "Платная клиника с удобной записью и оплатой через Кошелёк Sana.", true),
            new Clinic("Городская поликлиника №3 (ОСМС)", "Шымкент", ClinicType.FREE_OSMS, "ул. Желтоксан, 15", 4.1, "08:00 – 19:00", "+7 (7252) 44-03-03", "Государственная поликлиника по месту жительства и прикреплению ИИН.", true),

            // Тараз
            new Clinic("Sana Clinic Тараз", "Тараз", ClinicType.PAID, "пр. Толе би, 48", 4.9, "08:00 – 20:00", "+7 (7262) 45-10-01", "Цифровая частная клиника в центре Тараза: врачи высшей категории, ЭКГ, УЗИ и лаборатория.", true),
            new Clinic("Тараз Мед Диагностика", "Тараз", ClinicType.PAID, "пр. Жамбыла, 112", 4.8, "07:30 – 19:00", "+7 (7262) 45-10-02", "Диагностический центр и лаборатория анализов крови, гормонов и ПЦР.", true),
            new Clinic("Жамбыл Мед Центр", "Тараз", ClinicType.PAID, "ул. Абая, 145", 4.7, "08:00 – 19:30", "+7 (7262) 45-10-03", "Семейная частная клиника: приём терапевта, педиатра, невролога без направлений.", true),
            new Clinic("Городская поликлиника №5 (ОСМС)", "Тараз", ClinicType.FREE_OSMS, "мкр. Алатау, 24", 4.2, "08:00 – 19:00", "+7 (7262) 45-05-05", "Государственная поликлиника по прикреплению ИИН и пакету ГОБМП / ОСМС.", true),

            // Караганда
            new Clinic("Sana Clinic Караганда", "Караганда", ClinicType.PAID, "пр. Бухар-Жырау, 51", 4.8, "08:00 – 20:00", "+7 (7212) 41-10-01", "Частный медицинский центр нового поколения: приём специалистов и диагностика в день обращения.", true),
            new Clinic("Караганда Лаб Плюс", "Караганда", ClinicType.PAID, "ул. Ерубаева, 34", 4.7, "07:30 – 18:00", "+7 (7212) 41-10-02", "Полный спектр лабораторных исследований крови, мочи, кала и слюны.", true),
            new Clinic("МедЭксперт Караганда", "Караганда", ClinicType.PAID, "пр. Н. Абдирова, 16", 4.7, "08:30 – 19:30", "+7 (7212) 41-10-03", "Кардиология, неврология, эндокринология и УЗИ экспертного класса.", true),
            new Clinic("Поликлиника №1 Караганда (ОСМС)", "Караганда", ClinicType.FREE_OSMS, "ул. Гоголя, 42", 4.1, "08:00 – 19:00", "+7 (7212) 41-01-01", "Бесплатная медицинская помощь по прикреплению ИИН / ОСМС.", true),

            // Актобе
            new Clinic("Sana Clinic Актобе", "Актобе", ClinicType.PAID, "пр. Абилкайыр хана, 62", 4.8, "08:00 – 20:00", "+7 (7132) 52-10-01", "Платная клиника с онлайн-записью, лабораторией и защитой оплаты Кошельком Sana.", true),
            new Clinic("Актобе Диагностик Лаб", "Актобе", ClinicType.PAID, "ул. Молдагуловой, 30", 4.7, "07:30 – 18:30", "+7 (7132) 52-10-02", "Лаборатория быстрого цикла и функциональная диагностика.", true),
            new Clinic("Городская поликлиника №2 (ОСМС)", "Актобе", ClinicType.FREE_OSMS, "ул. Есет батыра, 108", 4.1, "08:00 – 19:00", "+7 (7132) 52-02-02", "Государственная поликлиника в рамках ГОБМП / ОСМС.", true)
        );
        clinicRepository.saveAll(clinics);
    }

    private void seedLabCatalog() {
        if (labTestCatalogRepository.count() > 0) return;

        List<LabTestCatalog> catalog = List.of(
            // Анализы крови (9)
            new LabTestCatalog("BLD-CBC", "BLOOD", "Общий анализ крови (ОАК с лейкоформулой и СОЭ)", 3500, "4–6 часов",
                "Сдавать утром натощак (8–12 часов без еды), можно пить чистую негазированную воду. За сутки исключить алкоголь и тяжёлые тренировки.",
                "Базовая оценка гемоглобина, эритроцитов, лейкоцитов, тромбоцитов и маркеров воспаления."),
            new LabTestCatalog("BLD-BIO", "BLOOD", "Биохимический анализ крови (базовый профиль)", 8900, "1 день",
                "Строго натощак 10–12 часов. Накануне избегать жирной, острой пищи и алкоголя.",
                "АЛТ, АСТ, билирубин, креатинин, мочевина, общий белок — оценка работы печени и почек."),
            new LabTestCatalog("BLD-GLU", "BLOOD", "Глюкоза и инсулин (индекс HOMA-IR)", 5200, "6 часов",
                "Сдавать строго натощак 8–12 часов утром. Не жевать жвачку и не пить кофе/чай до забора крови.",
                "Ранняя диагностика инсулинорезистентности, предиабета и сахарного диабета."),
            new LabTestCatalog("BLD-LIP", "BLOOD", "Липидный профиль (холестерин, ЛПНП, ЛПВП, триглицериды)", 6400, "1 день",
                "Натощак 12 часов. За 24 часа исключить жирную пищу и алкоголь.",
                "Оценка сердечно-сосудистых рисков и обмена липидов."),
            new LabTestCatalog("BLD-THY", "BLOOD", "Гормоны щитовидной железы (ТТГ, Т4 свободный)", 7800, "1 день",
                "Утром натощак до 10:00. Приём препаратов тироксина — только после сдачи крови.",
                "Диагностика гипотиреоза, гипертиреоза, причин усталости и колебаний веса."),
            new LabTestCatalog("BLD-VITD", "BLOOD", "Витамин D (25-OH витамин D)", 9500, "1 день",
                "За 4 часа не принимать пищу. За 2–3 дня по согласованию с врачом приостановить высокие дозы витамина D.",
                "Определение дефицита витамина D, влияющего на иммунитет, кости и энергию."),
            new LabTestCatalog("BLD-FER", "BLOOD", "Ферритин и сывороточное железо", 6200, "1 день",
                "Сдавать утром натощак. За 3 дня отменить препараты железа (если разрешил врач).",
                "Точное выявление скрытого дефицита железа и железодефицитной анемии."),
            new LabTestCatalog("BLD-COA", "BLOOD", "Коагулограмма (МНО, ПТВ, АЧТВ, фибриноген)", 7200, "1 день",
                "Строго натощак 8–12 часов. Сообщите лаборанту, если принимаете антикоагулянты.",
                "Оценка свёртываемости крови перед операциями, беременностью и при риске тромбозов."),
            new LabTestCatalog("BLD-GRP", "BLOOD", "Группа крови (ABO) и резус-фактор (Rh)", 4500, "4 часа",
                "Специальной подготовки не требуется; желательно не есть за 3–4 часа до забора крови.",
                "Точное лабораторное определение группы крови и резус-принадлежности."),

            // Анализы мочи (3)
            new LabTestCatalog("URN-GEN", "URINE", "Общий анализ мочи (ОАМ с микроскопией осадка)", 2200, "4 часа",
                "Собрать утреннюю среднюю порцию мочи в стерильный контейнер после гигиенического туалета. Накануне исключить свёклу и морковь.",
                "Оценка почек, мочевыводящих путей, выявление белка, лейкоцитов и глюкозы."),
            new LabTestCatalog("URN-NEC", "URINE", "Анализ мочи по Нечипоренко", 2800, "6 часов",
                "Строго средняя порция первой утренней мочи в стерильный контейнер; доставить в лабораторию в течение 2 часов.",
                "Количественный подсчёт лейкоцитов, эритроцитов и цилиндров при подозрении на пиелонефрит или цистит."),
            new LabTestCatalog("URN-BIO", "URINE", "Биохимия мочи (белок, креатинин, мочевая кислота)", 4800, "1 день",
                "Сбор по инструкции лаборатории (разовая утренняя или суточная порция). Исключить диуретики и алкоголь за 24 часа.",
                "Углублённая оценка фильтрационной функции почек и солевого обмена."),

            // Анализы кала (3)
            new LabTestCatalog("STL-COP", "STOOL", "Копрограмма (общий анализ кала)", 3400, "1 день",
                "Собрать образец в стерильный контейнер с ложечкой. За 3 дня исключить слабительные, ректальные свечи и активированный уголь.",
                "Оценка переваривания пищи, ферментной активности ЖКТ и воспалительных процессов кишечника."),
            new LabTestCatalog("STL-OCC", "STOOL", "Анализ кала на скрытую кровь (иммунохимический)", 4900, "1 день",
                "Исключить слабительные и клизмы за 48 часов. Не сдавать во время менструации и при кровоточивости дёсен.",
                "Высокочувствительный скрининг скрытых кровотечений ЖКТ."),
            new LabTestCatalog("STL-DYS", "STOOL", "Исследование кала на дисбактериоз и гельминты", 6800, "2–3 дня",
                "Доставить свежий образец в течение 2–3 часов в стерильном контейнере. За 5 дней не принимать антибиотики и пробиотики.",
                "Оценка микрофлоры кишечника и выявление паразитарных инвазий."),

            // Анализы слюны и мазки (3)
            new LabTestCatalog("SLV-COR", "SALIVA", "Кортизол по слюне (утренний профиль)", 6500, "1 день",
                "Собирать слюну через 30 минут после пробуждения. За 1 час не чистить зубы, не есть, не пить кофе и не курить.",
                "Неинвазивная оценка уровня стресса и функции надпочечников."),
            new LabTestCatalog("SLV-PCR", "SALIVA", "ПЦР-мазок (ОРВИ / Грипп A, B / COVID-19)", 7500, "6–12 часов",
                "За 3 часа до мазка не есть, не пить, не полоскать рот, не использовать спреи для горла и носа.",
                "Быстрая молекулярная диагностика респираторных вирусов."),
            new LabTestCatalog("SLV-BAK", "SALIVA", "Бакпосев из зева и носа с чувствительностью к антибиотикам", 6900, "3–5 дней",
                "Сдавать утром до чистки зубов и приёма пищи, до начала курса антибиотиков.",
                "Точное определение бактериального возбудителя и подбор безопасного антибиотика с учётом аллергий."),

            // Диагностика (3)
            new LabTestCatalog("DGN-ECG", "DIAGNOSTICS", "ЭКГ (Электрокардиограмма с расшифровкой кардиолога)", 4500, "30 минут",
                "За 2 часа избегать кофеина, энергетиков и интенсивных нагрузок. Перед процедурой спокойно посидеть 10 минут.",
                "Оценка ритма сердца, проводимости и исключение ишемических изменений."),
            new LabTestCatalog("DGN-US", "DIAGNOSTICS", "УЗИ органов брюшной полости (печень, желчный, поджелудочная)", 9500, "20 минут",
                "Строго натощак 6–8 часов. За 2 дня ограничить газообразующие продукты (бобовые, газировку, свежую выпечку).",
                "Безопасная визуальная диагностика органов брюшной полости на аппарате экспертного класса."),
            new LabTestCatalog("DGN-FLG", "DIAGNOSTICS", "Цифровая флюорография органов грудной клетки", 3200, "1 час",
                "Специальной подготовки не требуется. Перед снимком снять металлические украшения с шеи и груди.",
                "Ежегодный скрининг лёгких с минимальной лучевой нагрузкой и выдачей заключения в PDF+QR.")
        );
        labTestCatalogRepository.saveAll(catalog);
    }

    private void linkDoctorsToCitiesAndClinics() {
        List<Clinic> paidClinics = clinicRepository.findByTypeOrderByRatingDesc(ClinicType.PAID);
        if (paidClinics.isEmpty()) return;

        Clinic almatyClinic = findFirstByCity(paidClinics, "Алматы");
        Clinic astanaClinic = findFirstByCity(paidClinics, "Астана");
        Clinic shymkentClinic = findFirstByCity(paidClinics, "Шымкент");
        Clinic tarazClinic = findFirstByCity(paidClinics, "Тараз");
        Clinic karagandaClinic = findFirstByCity(paidClinics, "Караганда");
        Clinic aktobeClinic = findFirstByCity(paidClinics, "Актобе");

        // Link existing doctors to Almaty / Astana / Taraz clinics if not linked
        List<DoctorProfile> existing = doctorProfileRepository.findAll();
        for (int i = 0; i < existing.size(); i++) {
            DoctorProfile dp = existing.get(i);
            if (dp.getClinic() == null) {
                Clinic target = (i < 5) ? almatyClinic : (i < 7 ? astanaClinic : tarazClinic);
                if (target != null) {
                    dp.setClinic(target);
                    dp.setCity(target.getCity());
                    doctorProfileRepository.save(dp);
                }
            }
        }

        // Ensure every city has regional doctors available
        createRegionalDoctorIfMissing("astana.therapist@sana.app", "Др. Нурлан Сагынтаев", "+7 (7172) 210-10-11",
            "Therapist", "Терапевт", "Терапевт", "Отделение терапии Астана", "105", 10, 4.9, 142, 13000, astanaClinic);
        createRegionalDoctorIfMissing("astana.cardio@sana.app", "Др. Данара Мухамеджанова", "+7 (7172) 210-10-12",
            "Cardiologist", "Кардиолог", "Кардиолог", "Кардиоцентр Астана", "208", 13, 5.0, 195, 17500, astanaClinic);
        createRegionalDoctorIfMissing("shymkent.therapist@sana.app", "Др. Бекзат Омаров", "+7 (7252) 210-10-13",
            "Therapist", "Терапевт", "Терапевт", "Терапия Шымкент", "102", 8, 4.8, 118, 10000, shymkentClinic);
        createRegionalDoctorIfMissing("shymkent.ent@sana.app", "Др. Айнур Сейткалиева", "+7 (7252) 210-10-14",
            "ENT", "ЛОР-врач", "ЛОР дәрігері", "ЛОР отделение Шымкент", "203", 11, 4.9, 134, 12000, shymkentClinic);
        createRegionalDoctorIfMissing("taraz.therapist@sana.app", "Др. Ержан Болатбеков", "+7 (7262) 210-10-15",
            "Therapist", "Терапевт", "Терапевт", "Терапия Тараз", "101", 12, 4.9, 168, 9500, tarazClinic);
        createRegionalDoctorIfMissing("taraz.cardio@sana.app", "Др. Гульмира Токтарова", "+7 (7262) 210-10-16",
            "Cardiologist", "Кардиолог", "Кардиолог", "Кардиология Тараз", "205", 14, 5.0, 189, 13500, tarazClinic);
        createRegionalDoctorIfMissing("karaganda.therapist@sana.app", "Др. Сергей Ким", "+7 (7212) 210-10-17",
            "Therapist", "Терапевт", "Терапевт", "Терапия Караганда", "109", 9, 4.8, 104, 11000, karagandaClinic);
        createRegionalDoctorIfMissing("aktobe.therapist@sana.app", "Др. Асель Жумагулова", "+7 (7132) 210-10-18",
            "Therapist", "Терапевт", "Терапевт", "Терапия Актобе", "104", 10, 4.9, 96, 10500, aktobeClinic);
    }

    private void createRegionalDoctorIfMissing(
        String email, String fullName, String phone,
        String specialty, String specialtyRu, String specialtyKk, String dept, String room,
        int exp, double rating, int reviews, int fee, Clinic clinic
    ) {
        if (clinic == null || userRepository.existsByEmailIgnoreCase(email)) return;
        User u = new User(email, passwordEncoder.encode("Doctor123!"), fullName, phone, Role.DOCTOR, null);
        u.setCity(clinic.getCity());
        u = userRepository.save(u);

        DoctorProfile dp = new DoctorProfile();
        dp.setUser(u);
        dp.setSpecialty(specialty);
        dp.setSpecialtyRu(specialtyRu);
        dp.setSpecialtyKk(specialtyKk);
        dp.setDepartment(dept);
        dp.setRoomNumber(room);
        dp.setExperienceYears(exp);
        dp.setRating(rating);
        dp.setReviewCount(reviews);
        dp.setConsultationFee(fee);
        dp.setBio("Experienced clinical specialist at " + clinic.getName() + ".");
        dp.setBioRu("Опытный профильный специалист клиники «" + clinic.getName() + "». Приём без очередей и направлений.");
        dp.setBioKk("«" + clinic.getName() + "» клиникасының тәжірибелі маманы.");
        dp.setCity(clinic.getCity());
        dp.setClinic(clinic);
        dp.setAvailable(true);
        doctorProfileRepository.save(dp);
    }

    private void enrichDemoPatient() {
        Optional<User> patientOpt = userRepository.findByEmailIgnoreCase("patient@sana.app");
        if (patientOpt.isEmpty()) return;
        User patient = patientOpt.get();

        // Ensure demo patient has IIN, city, OSMS status, and Wallet
        boolean userChanged = false;
        if (patient.getIin() == null) {
            patient.setIin("980514350128");
            patient.setBirthDate(LocalDate.of(1998, 5, 14));
            patient.setGender("MALE");
            userChanged = true;
        }
        if (patient.getCity() == null || patient.getCity().isBlank()) {
            patient.setCity("Алматы");
            userChanged = true;
        }
        if (userChanged) {
            userRepository.save(patient);
        }

        // Auto-create starter 50 000 ₸ Sana Wallet
        walletService.getOrCreateWallet(patient.getId());

        // Seed multi-category lab results (Blood, Urine, Stool, Saliva) if missing
        medicalRecordRepository.findByPatientId(patient.getId()).ifPresent(mr -> {
            List<LabResult> existingLabs = labResultRepository.findByMedicalRecordIdOrderByPerformedAtDesc(mr.getId());
            boolean hasUrine = existingLabs.stream().anyMatch(l -> "URINE".equalsIgnoreCase(l.getCategory()));
            boolean hasStool = existingLabs.stream().anyMatch(l -> "STOOL".equalsIgnoreCase(l.getCategory()));
            boolean hasSaliva = existingLabs.stream().anyMatch(l -> "SALIVA".equalsIgnoreCase(l.getCategory()));

            // Ensure existing blood results have verification codes
            for (LabResult lr : existingLabs) {
                if (lr.getVerificationCode() == null) {
                    lr.setVerificationCode("SANA-LAB-BLD-" + lr.getId());
                    labResultRepository.save(lr);
                }
            }

            if (!hasUrine) {
                LabResult urine = new LabResult(
                    mr, "Общий анализ мочи (ОАМ) — Белок и лейкоциты", "Отрицательно (лейк. 2)", "в п/зр", "0 – 5 в п/зр",
                    "NORMAL", LocalDate.now().minusDays(6), "Sana Lab & Diagnostics Алматы"
                );
                urine.setCategory("URINE");
                urine.setVerificationCode("SANA-LAB-URN-2026");
                labResultRepository.save(urine);
            }
            if (!hasStool) {
                LabResult stool = new LabResult(
                    mr, "Копрограмма (общий анализ кала)", "Без патологических примесей", "—", "Норма",
                    "NORMAL", LocalDate.now().minusDays(10), "Sana Lab & Diagnostics Алматы"
                );
                stool.setCategory("STOOL");
                stool.setVerificationCode("SANA-LAB-STL-2026");
                labResultRepository.save(stool);
            }
            if (!hasSaliva) {
                LabResult saliva = new LabResult(
                    mr, "Кортизол по слюне (утренний профиль)", "24.8", "нмоль/л", "6.0 – 21.0",
                    "HIGH", LocalDate.now().minusDays(3), "Sana Lab & Diagnostics Алматы"
                );
                saliva.setCategory("SALIVA");
                saliva.setVerificationCode("SANA-LAB-SLV-2026");
                labResultRepository.save(saliva);
            }
        });
    }

    private Clinic findFirstByCity(List<Clinic> clinics, String city) {
        return clinics.stream()
            .filter(c -> c.getCity().equalsIgnoreCase(city))
            .findFirst()
            .orElse(clinics.get(0));
    }
}
