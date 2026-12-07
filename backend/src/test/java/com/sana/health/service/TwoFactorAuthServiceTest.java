package com.sana.health.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.repository.UserRepository;
import com.sana.health.service.pdf.QrCodeGenerator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

class TwoFactorAuthServiceTest {

    private final TwoFactorAuthService service = new TwoFactorAuthService(
        Mockito.mock(UserRepository.class),
        new BCryptPasswordEncoder(),
        new QrCodeGenerator(),
        new ObjectMapper()
    );

    @Test
    @DisplayName("RFC 6238 SHA-1 test vector matches standard 6-digit TOTP output")
    void shouldMatchRfc6238TestVectors() {
        // RFC 6238 Appendix B SHA-1 seed: ASCII "12345678901234567890"
        String rfcSecretBase32 = TwoFactorAuthService.encodeBase32(
            "12345678901234567890".getBytes(StandardCharsets.US_ASCII)
        );
        // At t = 59s, RFC 6238 8-digit SHA-1 value is 94287082 -> 6-digit TOTP is 287082
        String totp59 = service.generateTotpCodeForEpoch(rfcSecretBase32, 59L);
        assertThat(totp59).isEqualTo("287082");
        assertThat(service.verifyTotpCode(rfcSecretBase32, "287082", 59L)).isTrue();

        // At t = 1111111109s, RFC 6238 8-digit SHA-1 value is 07081804 -> 6-digit TOTP is 081804
        String totp111 = service.generateTotpCodeForEpoch(rfcSecretBase32, 1111111109L);
        assertThat(totp111).isEqualTo("081804");
        assertThat(service.verifyTotpCode(rfcSecretBase32, "081804", 1111111109L)).isTrue();
    }

    @Test
    @DisplayName("Generates valid Base32 secret, verifies current & ±1 window TOTP codes, and rejects ±2 window")
    void shouldVerifyClockSkewWindowAndRejectExpiredCodes() {
        String secret = service.generateSecret();
        assertThat(secret).matches("^[A-Z2-7]{32}$");

        long baseEpoch = 1_700_000_010L;
        String codeAtBase = service.generateTotpCodeForEpoch(secret, baseEpoch);
        assertThat(codeAtBase).matches("^\\d{6}$");

        // Exact step and ±1 step (30s) should succeed
        assertThat(service.verifyTotpCode(secret, codeAtBase, baseEpoch)).isTrue();
        assertThat(service.verifyTotpCode(secret, codeAtBase, baseEpoch + 30L)).isTrue();
        assertThat(service.verifyTotpCode(secret, codeAtBase, baseEpoch - 30L)).isTrue();

        // ±2 steps (60s+) should fail
        assertThat(service.verifyTotpCode(secret, codeAtBase, baseEpoch + 60L)).isFalse();
        assertThat(service.verifyTotpCode(secret, codeAtBase, baseEpoch - 60L)).isFalse();
        assertThat(service.verifyTotpCode(secret, "abcdef", baseEpoch)).isFalse();
    }

    @Test
    @DisplayName("Builds standard otpauth URI and generates valid Base64 PNG QR code via ZXing")
    void shouldGenerateOtpAuthUriAndBase64QrPng() {
        String secret = service.generateSecret();
        String uri = service.buildOtpAuthUri("patient@sana.app", secret);
        assertThat(uri).isEqualTo("otpauth://totp/Sana:patient@sana.app?secret=" + secret + "&issuer=Sana");

        String qrDataUri = service.generateQrCodeBase64(uri);
        assertThat(qrDataUri).startsWith("data:image/png;base64,");

        byte[] pngBytes = Base64.getDecoder().decode(qrDataUri.substring("data:image/png;base64,".length()));
        // PNG magic bytes: 89 50 4E 47
        assertThat(pngBytes.length).isGreaterThan(200);
        assertThat(pngBytes[0]).isEqualTo((byte) 0x89);
        assertThat(pngBytes[1]).isEqualTo((byte) 0x50);
        assertThat(pngBytes[2]).isEqualTo((byte) 0x4E);
        assertThat(pngBytes[3]).isEqualTo((byte) 0x47);
    }
}
