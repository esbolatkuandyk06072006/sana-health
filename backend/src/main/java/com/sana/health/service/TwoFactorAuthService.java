package com.sana.health.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sana.health.dto.AuthDtos.*;
import com.sana.health.entity.User;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.UserRepository;
import com.sana.health.service.pdf.QrCodeGenerator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * RFC 6238 TOTP Two-Factor Authentication Service:
 * - 160-bit Base32 secret generation
 * - HMAC-SHA1, 30s period, 6-digit OTP, ±1 interval clock-skew tolerance
 * - ZXing Base64 PNG QR code for Google Authenticator / Apple Passwords / Yandex Key
 * - 6 single-use BCrypt-hashed backup codes (XXXX-XXXX)
 */
@Service
public class TwoFactorAuthService {

    public static final String ISSUER = "Sana";
    public static final long TIME_STEP_SECONDS = 30L;
    public static final int TOTP_DIGITS = 6;
    public static final int CLOCK_SKEW_WINDOW = 1;
    public static final int BACKUP_CODES_COUNT = 6;

    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int[] BASE32_LOOKUP = new int[128];
    private static final String BACKUP_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    static {
        Arrays.fill(BASE32_LOOKUP, -1);
        for (int i = 0; i < BASE32_ALPHABET.length(); i++) {
            BASE32_LOOKUP[BASE32_ALPHABET.charAt(i)] = i;
        }
    }

    private final SecureRandom secureRandom = new SecureRandom();
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final QrCodeGenerator qrCodeGenerator;
    private final ObjectMapper objectMapper;

    public TwoFactorAuthService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        QrCodeGenerator qrCodeGenerator,
        ObjectMapper objectMapper
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.qrCodeGenerator = qrCodeGenerator;
        this.objectMapper = objectMapper;
    }

    public TwoFactorStatusResponse getStatus(Long userId) {
        User user = getUserOrThrow(userId);
        int remaining = user.isTwoFactorEnabled() ? readBackupHashes(user).size() : 0;
        return new TwoFactorStatusResponse(user.isTwoFactorEnabled(), remaining);
    }

    @Transactional
    public TwoFactorSetupResponse setup(Long userId) {
        User user = getUserOrThrow(userId);
        if (user.isTwoFactorEnabled()) {
            throw new BadRequestException("Двухфакторная аутентификация уже включена. Сначала отключите её.");
        }

        String secret = generateSecret();
        user.setTwoFactorSecret(secret);
        userRepository.save(user);

        String otpauthUri = buildOtpAuthUri(user.getEmail(), secret);
        String qrCodeBase64 = generateQrCodeBase64(otpauthUri);
        return new TwoFactorSetupResponse(qrCodeBase64, secret, otpauthUri);
    }

    @Transactional
    public TwoFactorEnableResponse enable(Long userId, String code) {
        User user = getUserOrThrow(userId);
        if (user.isTwoFactorEnabled()) {
            throw new BadRequestException("Двухфакторная аутентификация уже включена.");
        }
        if (user.getTwoFactorSecret() == null || user.getTwoFactorSecret().isBlank()) {
            throw new BadRequestException("Сначала начните настройку 2FA и отсканируйте QR-код.");
        }
        if (!verifyTotpCode(user.getTwoFactorSecret(), code)) {
            throw new BadRequestException("Неверный 6-значный код подтверждения. Проверьте время на устройстве и повторите.");
        }

        List<String> plainBackupCodes = generatePlainBackupCodes();
        List<String> hashedBackupCodes = plainBackupCodes.stream()
            .map(passwordEncoder::encode)
            .toList();

        user.setTwoFactorEnabled(true);
        user.setBackupCodes(writeBackupHashes(hashedBackupCodes));
        userRepository.save(user);

        return new TwoFactorEnableResponse(true, plainBackupCodes);
    }

    @Transactional
    public void disable(Long userId, TwoFactorDisableRequest request) {
        User user = getUserOrThrow(userId);
        if (!user.isTwoFactorEnabled()) {
            throw new BadRequestException("Двухфакторная аутентификация уже отключена.");
        }

        boolean hasPassword = request.password() != null && !request.password().isBlank();
        boolean hasCode = request.code() != null && !request.code().isBlank();
        if (!hasPassword && !hasCode) {
            throw new BadRequestException("Введите пароль или действующий 6-значный код для отключения 2FA.");
        }

        boolean verified = false;
        if (hasPassword && passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            verified = true;
        }
        if (!verified && hasCode && verifyTotpCode(user.getTwoFactorSecret(), request.code())) {
            verified = true;
        }
        if (!verified && hasCode && verifyAndConsumeBackupCode(user, request.code())) {
            verified = true;
        }

        if (!verified) {
            throw new BadRequestException("Неверный пароль или код подтверждения.");
        }

        user.setTwoFactorEnabled(false);
        user.setTwoFactorSecret(null);
        user.setBackupCodes(null);
        userRepository.save(user);
    }

    @Transactional
    public boolean verifyLoginCode(User user, String code) {
        if (!user.isTwoFactorEnabled() || user.getTwoFactorSecret() == null || code == null || code.isBlank()) {
            return false;
        }
        if (verifyTotpCode(user.getTwoFactorSecret(), code)) {
            return true;
        }
        return verifyAndConsumeBackupCode(user, code);
    }

    public String generateSecret() {
        byte[] buffer = new byte[20]; // 160-bit key (RFC 4226 / RFC 6238 recommended)
        secureRandom.nextBytes(buffer);
        return encodeBase32(buffer);
    }

    public String buildOtpAuthUri(String email, String secret) {
        return String.format("otpauth://totp/%s:%s?secret=%s&issuer=%s", ISSUER, email, secret, ISSUER);
    }

    public String generateQrCodeBase64(String otpauthUri) {
        byte[] png = qrCodeGenerator.generatePng(otpauthUri, 260);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }

    public boolean verifyTotpCode(String base32Secret, String code) {
        return verifyTotpCode(base32Secret, code, Instant.now().getEpochSecond());
    }

    public boolean verifyTotpCode(String base32Secret, String code, long epochSeconds) {
        if (base32Secret == null || base32Secret.isBlank() || code == null) {
            return false;
        }
        String normalized = code.replaceAll("[\\s-]+", "");
        if (!normalized.matches("\\d{6}")) {
            return false;
        }
        byte[] key = decodeBase32(base32Secret);
        if (key.length == 0) {
            return false;
        }

        long currentStep = Math.floorDiv(epochSeconds, TIME_STEP_SECONDS);
        byte[] providedBytes = normalized.getBytes(StandardCharsets.US_ASCII);
        for (int offset = -CLOCK_SKEW_WINDOW; offset <= CLOCK_SKEW_WINDOW; offset++) {
            String expected = computeTotp(key, currentStep + offset);
            if (MessageDigest.isEqual(providedBytes, expected.getBytes(StandardCharsets.US_ASCII))) {
                return true;
            }
        }
        return false;
    }

    public String generateCurrentTotpCode(String base32Secret) {
        return generateTotpCodeForEpoch(base32Secret, Instant.now().getEpochSecond());
    }

    public String generateTotpCodeForEpoch(String base32Secret, long epochSeconds) {
        byte[] key = decodeBase32(base32Secret);
        long step = Math.floorDiv(epochSeconds, TIME_STEP_SECONDS);
        return computeTotp(key, step);
    }

    private String computeTotp(byte[] secretKey, long counter) {
        try {
            byte[] counterBytes = ByteBuffer.allocate(8).putLong(counter).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secretKey, "HmacSHA1"));
            byte[] hash = mac.doFinal(counterBytes);

            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                | ((hash[offset + 1] & 0xFF) << 16)
                | ((hash[offset + 2] & 0xFF) << 8)
                | (hash[offset + 3] & 0xFF);
            int otp = binary % 1_000_000;
            return String.format("%0" + TOTP_DIGITS + "d", otp);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to compute TOTP code", e);
        }
    }

    private List<String> generatePlainBackupCodes() {
        List<String> codes = new ArrayList<>(BACKUP_CODES_COUNT);
        while (codes.size() < BACKUP_CODES_COUNT) {
            String code = randomSegment(4) + "-" + randomSegment(4);
            if (!codes.contains(code)) {
                codes.add(code);
            }
        }
        return codes;
    }

    private String randomSegment(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(BACKUP_ALPHABET.charAt(secureRandom.nextInt(BACKUP_ALPHABET.length())));
        }
        return sb.toString();
    }

    private boolean verifyAndConsumeBackupCode(User user, String inputCode) {
        String cleaned = inputCode.trim().toUpperCase().replaceAll("[^A-Z0-9]", "");
        if (cleaned.length() != 8) {
            return false;
        }
        String canonical = cleaned.substring(0, 4) + "-" + cleaned.substring(4);

        List<String> hashes = new ArrayList<>(readBackupHashes(user));
        for (int i = 0; i < hashes.size(); i++) {
            if (passwordEncoder.matches(canonical, hashes.get(i))) {
                hashes.remove(i);
                user.setBackupCodes(writeBackupHashes(hashes));
                userRepository.save(user);
                return true;
            }
        }
        return false;
    }

    private List<String> readBackupHashes(User user) {
        String raw = user.getBackupCodes();
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return List.of();
        }
    }

    private String writeBackupHashes(List<String> hashes) {
        try {
            return objectMapper.writeValueAsString(hashes);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to serialize backup codes", e);
        }
    }

    private User getUserOrThrow(Long userId) {
        return userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
    }

    public static String encodeBase32(byte[] data) {
        if (data == null || data.length == 0) return "";
        StringBuilder result = new StringBuilder((data.length * 8 + 4) / 5);
        int buffer = 0;
        int bitsLeft = 0;
        for (byte b : data) {
            buffer = (buffer << 8) | (b & 0xFF);
            bitsLeft += 8;
            while (bitsLeft >= 5) {
                int index = (buffer >> (bitsLeft - 5)) & 0x1F;
                bitsLeft -= 5;
                result.append(BASE32_ALPHABET.charAt(index));
            }
        }
        if (bitsLeft > 0) {
            int index = (buffer << (5 - bitsLeft)) & 0x1F;
            result.append(BASE32_ALPHABET.charAt(index));
        }
        return result.toString();
    }

    public static byte[] decodeBase32(String base32) {
        if (base32 == null || base32.isBlank()) return new byte[0];
        String cleaned = base32.trim().toUpperCase().replaceAll("[\\s=-]+", "");
        if (cleaned.isEmpty()) return new byte[0];

        byte[] out = new byte[(cleaned.length() * 5) / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int outPos = 0;
        for (int i = 0; i < cleaned.length(); i++) {
            char c = cleaned.charAt(i);
            if (c >= BASE32_LOOKUP.length || BASE32_LOOKUP[c] < 0) {
                throw new IllegalArgumentException("Invalid Base32 character: " + c);
            }
            buffer = (buffer << 5) | BASE32_LOOKUP[c];
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                out[outPos++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return outPos == out.length ? out : Arrays.copyOf(out, outPos);
    }
}
