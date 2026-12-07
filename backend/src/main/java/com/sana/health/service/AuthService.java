package com.sana.health.service;

import com.sana.health.dto.AuthDtos.*;
import com.sana.health.entity.DoctorProfile;
import com.sana.health.entity.MedicalRecord;
import com.sana.health.entity.Role;
import com.sana.health.entity.User;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.DoctorProfileRepository;
import com.sana.health.repository.MedicalRecordRepository;
import com.sana.health.repository.UserRepository;
import com.sana.health.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final TwoFactorAuthService twoFactorAuthService;
    private final SanaMapper mapper;

    public AuthService(
        UserRepository userRepository,
        DoctorProfileRepository doctorProfileRepository,
        MedicalRecordRepository medicalRecordRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        TwoFactorAuthService twoFactorAuthService,
        SanaMapper mapper
    ) {
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.twoFactorAuthService = twoFactorAuthService;
        this.mapper = mapper;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepository.existsByEmailIgnoreCase(req.email())) {
            throw new BadRequestException("Пользователь с таким email уже зарегистрирован.");
        }
        User user = new User(
            req.email().trim().toLowerCase(),
            passwordEncoder.encode(req.password()),
            req.fullName().trim(),
            req.phone(),
            Role.PATIENT,
            null
        );
        user = userRepository.save(user);

        MedicalRecord record = new MedicalRecord();
        record.setPatient(user);
        record.setBloodType("Не указана");
        medicalRecordRepository.save(record);

        String token = jwtService.generateToken(user);
        return AuthResponse.success(token, jwtService.getExpirationMs(), mapper.toUserDto(user, null));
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
