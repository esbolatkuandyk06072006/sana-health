package com.sana.health.config;

import com.sana.health.entity.*;
import com.sana.health.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("!test")
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final AllergyRepository allergyRepository;
    private final LabResultRepository labResultRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
        UserRepository userRepository,
        DoctorProfileRepository doctorProfileRepository,
        MedicalRecordRepository medicalRecordRepository,
        AllergyRepository allergyRepository,
        LabResultRepository labResultRepository,
        AppointmentRepository appointmentRepository,
        PrescriptionRepository prescriptionRepository,
        NotificationRepository notificationRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.allergyRepository = allergyRepository;
        this.labResultRepository = labResultRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Admin Account
        User admin = userRepository.save(new User(
            "admin@sana.app",
            passwordEncoder.encode("Admin123!"),
            "Алия Касымова",
            "+7 (701) 500-01-01",
            Role.ADMIN,
            "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?w=240&h=240&fit=crop&crop=faces"
        ));

        // 2. Demo Patients
        User patient = userRepository.save(new User(
            "patient@sana.app",
            passwordEncoder.encode("Patient123!"),
            "Данияр Серикбаев",
            "+7 (707) 412-88-19",
            Role.PATIENT,
            "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=240&h=240&fit=crop&crop=faces"
        ));

        User patient2 = userRepository.save(new User(
            "madina.patient@sana.app",
            passwordEncoder.encode("Patient123!"),
            "Мадина Толегенова",
            "+7 (705) 318-44-20",
            Role.PATIENT,
            "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=240&h=240&fit=crop&crop=faces"
        ));

        // 3. Seed 9 Doctors across key specialties (first one is demo login doctor@sana.app)
        List<DoctorProfile> doctors = new ArrayList<>();
        doctors.add(createDoctor(
            "doctor@sana.app", "Doctor123!", "Др. Айгерим Нурланова", "+7 (701) 210-10-01",
            "https://images.unsplash.com/photo-1559839734-2b71ea197ec2?w=280&h=280&fit=crop&crop=faces",
            "Therapist", "Терапевт", "Терапевт", "Отделение общей терапии", "204",
            11, 4.9, 214, 12000,
            "Evidence-based family medicine, respiratory infections, preventive check-ups.",
            "Доказательная терапия, диагностика ОРВИ, профилактические чек-апы и ведение хронических состояний.",
            "Дәлелді медицина терапевті, ЖРВИ диагностикасы, алдын алу тексерулері."
        ));
        doctors.add(createDoctor(
            "ent@sana.app", "Doctor123!", "Др. Тимур Ахметов", "+7 (701) 210-10-02",
            "https://images.unsplash.com/photo-1612349317150-e413f6a5b16d?w=280&h=280&fit=crop&crop=faces",
            "ENT", "ЛОР-врач", "ЛОР дәрігері", "Отоларингология", "308",
            9, 4.9, 178, 14000,
            "ENT specialist focused on acute tonsillitis, sinusitis, and endoscopic diagnostics.",
            "Специалист по заболеваниям горла, носа и уха. Эндоскопический осмотр, лечение ангин и синуситов.",
            "Тамақ, мұрын және құлақ ауруларын емдеу маманы, эндоскопиялық диагностика."
        ));
        doctors.add(createDoctor(
            "cardio@sana.app", "Doctor123!", "Др. Сауле Жумабаева", "+7 (701) 210-10-03",
            "https://images.unsplash.com/photo-1594824476967-48c8b964273f?w=280&h=280&fit=crop&crop=faces",
            "Cardiologist", "Кардиолог", "Кардиолог", "Кардиоцентр", "401",
            15, 5.0, 312, 18000,
            "Senior cardiologist specializing in hypertension, ECG diagnostics, and arrhythmia prevention.",
            "Кардиолог высшей категории: диагностика гипертонии, ЭКГ, профилактика аритмий и сердечных рисков.",
            "Жоғары санатты кардиолог: қан қысымы, ЭКГ және жүрек-қантамыр ауруларының алдын алу."
        ));
        doctors.add(createDoctor(
            "neuro@sana.app", "Doctor123!", "Др. Арман Есенов", "+7 (701) 210-10-04",
            "https://images.unsplash.com/photo-1622253692010-333f2da6031d?w=280&h=280&fit=crop&crop=faces",
            "Neurologist", "Невролог", "Невролог", "Неврология", "312",
            10, 4.8, 145, 16000,
            "Migraine therapy, spine health, sleep disorders, and modern neuro-diagnostics.",
            "Лечение мигреней, болей в спине, нарушений сна и вегетативных расстройств по международным протоколам.",
            "Бас сақинасы, арқа ауруы және ұйқы бұзылыстарын заманауи хаттамалар бойынша емдеу."
        ));
        doctors.add(createDoctor(
            "derma@sana.app", "Doctor123!", "Др. Динара Байжанова", "+7 (701) 210-10-05",
            "https://images.unsplash.com/photo-1651008376811-b90baee60c1f?w=280&h=280&fit=crop&crop=faces",
            "Dermatologist", "Дерматолог", "Дерматолог", "Дерматология", "215",
            8, 4.9, 193, 14500,
            "Clinical dermatology, dermatoscopy, allergy skin reactions, and acne protocols.",
            "Клиническая дерматология, дерматоскопия, аллергические дерматиты и современная терапия акне.",
            "Клиникалық дерматология, дерматоскопия және аллергиялық тері ауруларын емдеу."
        ));
        doctors.add(createDoctor(
            "gastro@sana.app", "Doctor123!", "Др. Руслан Искаков", "+7 (701) 210-10-06",
            "https://images.unsplash.com/photo-1537368910025-700350fe46c7?w=280&h=280&fit=crop&crop=faces",
            "Gastroenterologist", "Гастроэнтеролог", "Гастроэнтеролог", "Гастроэнтерология", "209",
            12, 4.8, 161, 15000,
            "Digestive health, gastritis, GERD, microbiome restoration and ultrasound interpretation.",
            "Диагностика и лечение заболеваний ЖКТ, гастрита, ГЭРБ и нарушений пищеварения.",
            "Асқазан-ішек жолдары ауруларын диагностикалау және кешенді емдеу."
        ));
        doctors.add(createDoctor(
            "ophtha@sana.app", "Doctor123!", "Др. Асемгуль Садыкова", "+7 (701) 210-10-07",
            "https://images.unsplash.com/photo-1527613426441-4da17471b66d?w=280&h=280&fit=crop&crop=faces",
            "Ophthalmologist", "Офтальмолог", "Офтальмолог", "Офтальмология", "105",
            7, 4.9, 129, 13500,
            "Vision correction, digital eye strain, OCT diagnostics and corneal health.",
            "Компьютерная диагностика зрения, синдром сухого глаза и подбор современной коррекции.",
            "Көру өткірлігін компьютерлік диагностикалау және көз ауруларын емдеу."
        ));
        doctors.add(createDoctor(
            "endo@sana.app", "Doctor123!", "Др. Марат Омаров", "+7 (701) 210-10-08",
            "https://images.unsplash.com/photo-1582750433449-648ed127bb54?w=280&h=280&fit=crop&crop=faces",
            "Endocrinologist", "Эндокринолог", "Эндокринолог", "Эндокринология", "305",
            13, 4.9, 184, 16500,
            "Thyroid balance, metabolic health, diabetes management, and vitamin deficiency panels.",
            "Заболевания щитовидной железы, коррекция метаболизма, ведение диабета и дефицитных состояний.",
            "Қалқанша безі аурулары, зат алмасу және гормоналды теңгерімді қалпына келтіру."
        ));
        doctors.add(createDoctor(
            "pedia@sana.app", "Doctor123!", "Др. Гульнара Алиева", "+7 (701) 210-10-09",
            "https://images.unsplash.com/photo-1614608682850-e0d6ed316d47?w=280&h=280&fit=crop&crop=faces",
            "Pediatrician", "Педиатр", "Педиатр", "Детское отделение", "102",
            14, 5.0, 267, 13000,
            "Gentle evidence-based pediatrics, vaccination guidance, and child immunity care.",
            "Бережная доказательная педиатрия, наблюдение детей с рождения и календарь вакцинации.",
            "Дәлелді педиатрия, балалардың денсаулығын бақылау және екпе кеңесі."
        ));

        DoctorProfile demoDoctor = doctors.get(0); // Др. Айгерим Нурланова
        DoctorProfile entDoctor = doctors.get(1);  // Др. Тимур Ахметов

        // 4. Rich EMR for Demo Patient (including Penicillin & Aspirin allergies for Allergy Guard demo!)
        MedicalRecord mr = new MedicalRecord();
        mr.setPatient(patient);
        mr.setBloodType("A(II) Rh+");
        mr.setHeightCm(178);
        mr.setWeightKg(74.5);
        mr.setChronicConditions("Сезонный аллергический ринит (весна), лёгкая миопия (-1.25)");
        mr.setEmergencyContact("Серикбаева А.К. (мать) • +7 (701) 309-12-44");
        mr.setClinicalNotes("Пациент наблюдается профилактически. Обязательна проверка Allergy Guard перед назначением бета-лактамных антибиотиков и НПВС.");
        mr = medicalRecordRepository.save(mr);

        allergyRepository.saveAll(List.of(
            new Allergy(mr, "Пенициллин", "Penicillin / Amoxicillin", "HIGH",
                "Отёк Квинке, выраженная крапивница — строгий запрет бета-лактамов", LocalDate.of(2021, 5, 14)),
            new Allergy(mr, "Аспирин (НПВС)", "Acetylsalicylic acid", "MODERATE",
                "Кожная сыпь и бронхоспазм при приёме салицилатов", LocalDate.of(2023, 2, 10))
        ));

        labResultRepository.saveAll(List.of(
            new LabResult(mr, "Общий анализ крови — Гемоглобин (HGB)", "148", "г/л", "130–160", "NORMAL", LocalDate.now().minusDays(12), "Др. Айгерим Нурланова"),
            new LabResult(mr, "Витамин D (25-OH)", "24.6", "нг/мл", "30–100", "ATTENTION", LocalDate.now().minusDays(12), "Др. Марат Омаров"),
            new LabResult(mr, "Глюкоза венозной крови", "4.9", "ммоль/л", "3.9–5.5", "NORMAL", LocalDate.now().minusDays(28), "Др. Айгерим Нурланова"),
            new LabResult(mr, "С-реактивный белок (CRP)", "1.8", "мг/л", "< 5.0", "NORMAL", LocalDate.now().minusDays(28), "Др. Айгерим Нурланова")
        ));

        // Second patient EMR
        MedicalRecord mr2 = new MedicalRecord();
        mr2.setPatient(patient2);
        mr2.setBloodType("O(I) Rh+");
        mr2.setHeightCm(165);
        mr2.setWeightKg(56.0);
        mr2.setChronicConditions("Не выявлены");
        medicalRecordRepository.save(mr2);

        // 5. Appointments & Today's Live Queue
        LocalDate today = LocalDate.now();
        Appointment queueAppt1 = new Appointment();
        queueAppt1.setPatient(patient2);
        queueAppt1.setDoctor(demoDoctor);
        queueAppt1.setAppointmentDate(today);
        queueAppt1.setStartTime(LocalTime.of(10, 0));
        queueAppt1.setEndTime(LocalTime.of(10, 30));
        queueAppt1.setStatus(AppointmentStatus.IN_PROGRESS);
        queueAppt1.setQueueNumber(1);
        queueAppt1.setQueueTicket("A-001");
        queueAppt1.setReason("Профилактический чек-ап и расшифровка анализов");
        appointmentRepository.save(queueAppt1);

        Appointment queueAppt2 = new Appointment();
        queueAppt2.setPatient(patient);
        queueAppt2.setDoctor(demoDoctor);
        queueAppt2.setAppointmentDate(today);
        queueAppt2.setStartTime(LocalTime.of(11, 0));
        queueAppt2.setEndTime(LocalTime.of(11, 30));
        queueAppt2.setStatus(AppointmentStatus.CHECKED_IN);
        queueAppt2.setQueueNumber(2);
        queueAppt2.setQueueTicket("A-002");
        queueAppt2.setReason("Першение в горле, субфебрильная температура 37.6°C");
        appointmentRepository.save(queueAppt2);

        Appointment pastAppt = new Appointment();
        pastAppt.setPatient(patient);
        pastAppt.setDoctor(entDoctor);
        pastAppt.setAppointmentDate(today.minusDays(14));
        pastAppt.setStartTime(LocalTime.of(14, 0));
        pastAppt.setEndTime(LocalTime.of(14, 30));
        pastAppt.setStatus(AppointmentStatus.COMPLETED);
        pastAppt.setReason("Плановый осмотр ЛОР, сезонный ринит");
        pastAppt.setDoctorNotes("Слизистая слегка отёчна, назначены антигистаминные и солевое орошение. Контроль через 2 недели.");
        appointmentRepository.save(pastAppt);

        // 6. Seed Verified Prescriptions & Medical Certificate with QR codes
        Prescription rx1 = new Prescription();
        rx1.setVerificationCode("SANA-RX-2026A1");
        rx1.setDocumentType(DocumentType.PRESCRIPTION);
        rx1.setPatient(patient);
        rx1.setDoctor(demoDoctor);
        rx1.setAppointment(pastAppt);
        rx1.setMedicationName("Азитромицин 500 мг (безопасная альтернатива пенициллину)");
        rx1.setActiveIngredient("Azithromycin");
        rx1.setDosage("500 мг");
        rx1.setFrequency("1 раз в сутки за 1 час до еды");
        rx1.setDurationDays(3);
        rx1.setDiagnosis("Острый фарингит (J02.9)");
        rx1.setInstructions("Подобран с учётом аллергии на пенициллин. Обильное тёплое питьё, повторный осмотр при сохранении температуры.");
        rx1.setValidUntil(today.plusDays(30));
        rx1.setStatus("ACTIVE");
        prescriptionRepository.save(rx1);

        Prescription cert = new Prescription();
        cert.setVerificationCode("SANA-CERT-2026B2");
        cert.setDocumentType(DocumentType.MEDICAL_CERTIFICATE);
        cert.setPatient(patient);
        cert.setDoctor(demoDoctor);
        cert.setMedicationName("Медицинская справка 075/у — Допуск к занятиям и спорту");
        cert.setActiveIngredient("Medical Clearance Certificate");
        cert.setDosage("—");
        cert.setFrequency("—");
        cert.setDurationDays(180);
        cert.setDiagnosis("Практически здоров, противопоказаний к физическим нагрузкам нет");
        cert.setInstructions("Действительна для предъявления по месту учёбы и в спортивные секции.");
        cert.setValidUntil(today.plusDays(180));
        cert.setStatus("ACTIVE");
        prescriptionRepository.save(cert);

        // 7. Initial Notifications
        notificationRepository.save(new NotificationEvent(
            patient,
            "Добро пожаловать в Sana",
            "Ваш талон живой очереди A-002 активен. Врач: Др. Айгерим Нурланова, каб. 204.",
            "APPOINTMENT_CONFIRMED"
        ));
    }

    private DoctorProfile createDoctor(
        String email, String password, String fullName, String phone, String avatarUrl,
        String specialty, String specialtyRu, String specialtyKk, String department, String room,
        int exp, double rating, int reviews, int fee,
        String bio, String bioRu, String bioKk
    ) {
        User u = userRepository.save(new User(
            email, passwordEncoder.encode(password), fullName, phone, Role.DOCTOR, avatarUrl
        ));
        DoctorProfile dp = new DoctorProfile();
        dp.setUser(u);
        dp.setSpecialty(specialty);
        dp.setSpecialtyRu(specialtyRu);
        dp.setSpecialtyKk(specialtyKk);
        dp.setDepartment(department);
        dp.setRoomNumber(room);
        dp.setExperienceYears(exp);
        dp.setRating(rating);
        dp.setReviewCount(reviews);
        dp.setConsultationFee(fee);
        dp.setBio(bio);
        dp.setBioRu(bioRu);
        dp.setBioKk(bioKk);
        dp.setWorkStartHour(9);
        dp.setWorkEndHour(18);
        dp.setSlotDurationMinutes(30);
        dp.setLanguages("RU, ҚАЗ, EN");
        dp.setAvailable(true);
        return doctorProfileRepository.save(dp);
    }
}
