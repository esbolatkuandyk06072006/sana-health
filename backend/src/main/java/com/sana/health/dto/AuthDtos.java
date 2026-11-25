package com.sana.health.dto;

import com.sana.health.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
    ) {}

    public record RegisterRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 6, max = 64) String password,
        @NotBlank @Size(min = 2, max = 120) String fullName,
        String phone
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
        String email,
        String fullName,
        String phone,
        Role role,
        String avatarUrl,
        String preferredLanguage,
        Long doctorProfileId,
        Instant createdAt
    ) {}

    public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInMs,
        UserDto user
    ) {}
}
