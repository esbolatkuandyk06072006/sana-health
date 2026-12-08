package com.sana.health.dto;

import com.sana.health.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record RegisterRequest(
        @NotBlank(message = "ИИН обязателен")
        @Pattern(regexp = "\\d{12}", message = "ИИН должен состоять ровно из 12 цифр")
        String iin,
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 64) String password,
        @NotBlank @Size(min = 2, max = 120) String fullName,
        String phone,
        LocalDate birthDate,
        String gender,
        String bloodType,
        List<String> allergies,
        String chronicConditions,
        String emergencyContact
    ) {}

    public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 120) String fullName,
        String phone,
        String preferredLanguage
    ) {}

    public record ChangePasswordRequest(
        @NotBlank String currentPassword,
        @NotBlank @Size(min = 6, max = 64) String newPassword
    ) {}

    public record UserDto(
        Long id,
        String iin,
        String email,
        String fullName,
        String phone,
        LocalDate birthDate,
        String gender,
        Role role,
        String avatarUrl,
        String preferredLanguage,
        Long doctorProfileId,
        boolean twoFactorEnabled,
        Instant createdAt
    ) {}

    public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        UserDto user,
        boolean requiresTwoFactor,
        String tempToken
    ) {
        public static AuthResponse success(String accessToken, long expiresInMs, UserDto user) {
            return new AuthResponse(accessToken, "Bearer", expiresInMs, user, false, null);
        }

        public static AuthResponse twoFactorRequired(String tempToken) {
            return new AuthResponse(null, null, 0L, null, true, tempToken);
        }
    }

    public record TwoFactorStatusResponse(
        boolean enabled,
        int remainingBackupCodes
    ) {}

    public record TwoFactorSetupResponse(
        String qrCodeBase64,
        String manualKey,
        String otpauthUri
    ) {}

    public record TwoFactorCodeRequest(
        @NotBlank String code
    ) {}

    public record TwoFactorEnableResponse(
        boolean enabled,
        List<String> backupCodes
    ) {}

    public record TwoFactorDisableRequest(
        String password,
        String code
    ) {}

    public record VerifyTwoFactorRequest(
        @NotBlank String tempToken,
        @NotBlank String code
    ) {}
}
