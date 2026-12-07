package com.sana.health.security;

import com.sana.health.entity.Role;
import com.sana.health.entity.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtSecurityTest {

    private final JwtService jwtService = new JwtService(
        "U2FuYUhlYWx0aFNlY3VyZUpXVFNlY3JldEtleUZvckphdmEyMVNwcmluZ0Jvb3QzMjAyNg==",
        3600000L
    );

    @Test
    @DisplayName("Generates valid JWT token with email and role claims and rejects tampered tokens")
    void shouldGenerateValidateAndRejectTamperedJwt() {
        User user = new User("doctor@sana.app", "encoded", "Др. Айгерим", "+7701", Role.DOCTOR, null);
        user.setId(7L);

        String token = jwtService.generateToken(user);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractEmail(token)).isEqualTo("doctor@sana.app");
        assertThat(jwtService.extractRole(token)).isEqualTo("DOCTOR");
        assertThat(jwtService.isTokenValid(token, "doctor@sana.app")).isTrue();
        assertThat(jwtService.isTokenValid(token, "other@sana.app")).isFalse();
        assertThat(jwtService.isTokenValid(token + "tampered", "doctor@sana.app")).isFalse();
    }

    @Test
    @DisplayName("Temp 2FA token has scope=2FA_PENDING and cannot pass normal access token validation")
    void shouldRejectTempTwoFactorTokenAsRegularAccessToken() {
        User user = new User("patient@sana.app", "encoded", "Данияр", "+7707", Role.PATIENT, null);
        user.setId(3L);

        String tempToken = jwtService.generateTempTwoFactorToken(user);

        assertThat(jwtService.extractScope(tempToken)).isEqualTo(JwtService.SCOPE_2FA_PENDING);
        assertThat(jwtService.isTempTwoFactorTokenValid(tempToken)).isTrue();
        assertThat(jwtService.isAccessTokenValid(tempToken, "patient@sana.app")).isFalse();
        assertThat(jwtService.isTokenValid(tempToken, "patient@sana.app")).isFalse();
    }
}
