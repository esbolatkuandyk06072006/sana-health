package com.sana.health.service;

import com.sana.health.dto.AuthDtos.*;
import com.sana.health.entity.Allergy;
import com.sana.health.entity.DoctorProfile;
import com.sana.health.entity.MedicalRecord;
import com.sana.health.entity.Role;
import com.sana.health.entity.User;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.AllergyRepository;
import com.sana.health.repository.DoctorProfileRepository;
import com.sana.health.repository.MedicalRecordRepository;
import com.sana.health.repository.UserRepository;
import com.sana.health.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    private static final Map<String, String[]> KNOWN_ALLERGIES = Map.of(
        "пенициллин", new String[]{"Penicillin / Amoxicillin", "HIGH", "Заявлена при регистрации (запрет бета-лактамов)"},
        "penicillin", new String[]{"Penicillin / Amoxicillin", "HIGH", "Reported at registration (beta-lactam restriction)"},
        "аспирин", new String[]{"Acetylsalicylic acid", "MODERATE", "Заявлена при регистрации (НПВС / салицилаты)"},
        "aspirin", new String[]{"Acetylsalicylic acid", "MODERATE", "Reported at registration (NSAID / salicylates)"},
        "лидокаин", new String[]{"Lidocaine", "HIGH", "Заявлена при регистрации (местные анестетики)"},
        "lidocaine", new String[]{"Lidocaine", "HIGH", "Reported at registration (local anesthetics)"},
        "ибупрофен", new String[]{"Ibuprofen", "MODERATE", "Заявлена при регистрации (НПВС)"},
        "ibuprofen", new String[]{"Ibuprofen", "MODERATE", "Reported at registration (NSAID)"},
        "пыльца", new String[]{"Pollen", "LOW", "Сезонная аллергическая реакция"},
        "pollen", new String[]{"Pollen", "LOW", "Seasonal allergic reaction"}
    );

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final AllergyRepository allergyRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TwoFactorAuthService twoFactorAuthService;
    private final SanaMapper mapper;

    public AuthService(
        UserRepository userRepository,
        DoctorProfileRepository doctorProfileRepository,
        MedicalRecordRepository medicalRecordRepository,
        AllergyRepository allergyRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        TwoFactorAuthService twoFactorAuthService,
        SanaMapper mapper
    ) {
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.allergyRepository = allergyRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.twoFactorAuthService = twoFactorAuthService;
        this.mapper = mapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase();
        String normalizedIin = req.iin().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new BadRequestException("Пользователь с таким email уже зарегистрирован.");
        }
        if (userRepository.existsByIin(normalizedIin)) {
            throw new BadRequestException("Пользователь с таким ИИН уже зарегистрирован.");
        }

        ParsedIin parsedIin = parseKazakhstanIin(normalizedIin);

        User user = new User(
            normalizedEmail,
            passwordEncoder.encode(req.password()),
            req.fullName().trim(),
            req.phone() != null ? req.phone().trim() : null,
            Role.PATIENT,
            null
        );
        user.setIin(normalizedIin);
        user.setBirthDate(req.birthDate() != null ? req.birthDate() : parsedIin.birthDate());
        user.setGender(req.gender() != null && !req.gender().isBlank() ? req.gender().trim().toUpperCase() : parsedIin.gender());
        user = userRepository.save(user);

        MedicalRecord record = new MedicalRecord();
        record.setPatient(user);
        record.setBloodType(
            req.bloodType() != null && !req.bloodType().isBlank()
                ? req.bloodType().trim()
                : "Не указана"
        );
        record.setChronicConditions(
            req.chronicConditions() != null && !req.chronicConditions().isBlank()
                ? req.chronicConditions().trim()
                : "Не указаны"
        );
        if (req.emergencyContact() != null && !req.emergencyContact().isBlank()) {
            record.setEmergencyContact(req.emergencyContact().trim());
        }
        record = medicalRecordRepository.save(record);

        List<String> incomingAllergies = req.allergies();
        if (incomingAllergies != null && !incomingAllergies.isEmpty()) {
            for (String raw : incomingAllergies) {
                if (raw == null || raw.isBlank()) continue;
                String substance = raw.trim();
                String lower = substance.toLowerCase();
                if (lower.equals("нет аллергий") || lower.equals("аллергия жоқ") || lower.equals("no allergies")) {
                    continue;
                }
                String[] meta = KNOWN_ALLERGIES.get(lower);
                String activeIngredient = meta != null ? meta[0] : substance;
                String severity = meta != null ? meta[1] : "MODERATE";
                String reaction = meta != null ? meta[2] : "Указана пациентом при регистрации";
                allergyRepository.save(new Allergy(record, substance, activeIngredient, severity, reaction, LocalDate.now()));
            }
        }

        String token = jwtService.generateToken(user);
        return AuthResponse.success(token, jwtService.getExpirationMs(), mapper.toUserDto(user, null));
    }

    private record ParsedIin(LocalDate birthDate, String gender) {}

    private ParsedIin parseKazakhstanIin(String iin) {
        if (iin == null || !iin.matches("\\d{12}")) {
            throw new BadRequestException("ИИН должен состоять ровно из 12 цифр.");
        }
        int yy = Integer.parseInt(iin.substring(0, 2));
        int mm = Integer.parseInt(iin.substring(2, 4));
        int dd = Integer.parseInt(iin.substring(4, 6));
        int centuryGender = Character.getNumericValue(iin.charAt(6));

        int centuryBase;
        String gender;
        switch (centuryGender) {
            case 1 -> { centuryBase = 1800; gender = "MALE"; }
            case 2 -> { centuryBase = 1800; gender = "FEMALE"; }
            case 3 -> { centuryBase = 1900; gender = "MALE"; }
            case 4 -> { centuryBase = 1900; gender = "FEMALE"; }
            case 5 -> { centuryBase = 2000; gender = "MALE"; }
            case 6 -> { centuryBase = 2000; gender = "FEMALE"; }
            default -> throw new BadRequestException("Некорректный ИИН: 7-я цифра должна быть от 1 до 6.");
        }

        try {
            LocalDate birthDate = LocalDate.of(centuryBase + yy, mm, dd);
            if (birthDate.isAfter(LocalDate.now())) {
                throw new BadRequestException("Некорректный ИИН: дата рождения не может быть в будущем.");
            }
            return new ParsedIin(birthDate, gender);
        } catch (DateTimeException e) {
            throw new BadRequestException("Некорректный ИИН: неверная дата рождения в первых 6 цифрах.");
        }
    }

    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password())
        );
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));

        if (user.isTwoFactorEnabled()) {
            String tempToken = jwtService.generateTempTwoFactorToken(user);
            return AuthResponse.twoFactorRequired(tempToken);
        }

        Long doctorProfileId = doctorProfileRepository.findByUserId(user.getId())
            .map(DoctorProfile::getId)
            .orElse(null);
        String token = jwtService.generateToken(user);
        return AuthResponse.success(token, jwtService.getExpirationMs(), mapper.toUserDto(user, doctorProfileId));
    }

    @Transactional
    public AuthResponse verifyTwoFactor(VerifyTwoFactorRequest req) {
        if (!jwtService.isTempTwoFactorTokenValid(req.tempToken())) {
            throw new BadRequestException("Сессия подтверждения 2FA истекла или недействительна. Выполните вход повторно.");
        }
        String email = jwtService.extractEmail(req.tempToken());
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));

        if (!twoFactorAuthService.verifyLoginCode(user, req.code())) {
            throw new BadRequestException("Неверный код подтверждения 2FA или резервный код.");
        }

        Long doctorProfileId = doctorProfileRepository.findByUserId(user.getId())
            .map(DoctorProfile::getId)
            .orElse(null);
        String token = jwtService.generateToken(user);
        return AuthResponse.success(token, jwtService.getExpirationMs(), mapper.toUserDto(user, doctorProfileId));
    }

    public UserDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        Long doctorProfileId = doctorProfileRepository.findByUserId(user.getId())
            .map(DoctorProfile::getId)
            .orElse(null);
        return mapper.toUserDto(user, doctorProfileId);
    }

    @Transactional
    public UserDto updateProfile(Long userId, UpdateProfileRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        user.setFullName(req.fullName().trim());
        user.setPhone(req.phone());
        if (req.preferredLanguage() != null && !req.preferredLanguage().isBlank()) {
            user.setPreferredLanguage(req.preferredLanguage().toLowerCase());
        }
        user = userRepository.save(user);
        Long doctorProfileId = doctorProfileRepository.findByUserId(user.getId())
            .map(DoctorProfile::getId)
            .orElse(null);
        return mapper.toUserDto(user, doctorProfileId);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Текущий пароль указан неверно.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);
    }
}
