package com.sana.health.controller;

import com.sana.health.dto.AuthDtos.*;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.AuthService;
import com.sana.health.service.TwoFactorAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Регистрация, вход по JWT, двухфакторная аутентификация (2FA TOTP), профиль и смена пароля")
public class AuthController {

    private final AuthService authService;
    private final TwoFactorAuthService twoFactorAuthService;

    public AuthController(AuthService authService, TwoFactorAuthService twoFactorAuthService) {
        this.authService = authService;
        this.twoFactorAuthService = twoFactorAuthService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Регистрация нового пациента")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Вход по email и паролю (выдаёт JWT или временный tempToken при включённой 2FA)")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/verify-2fa")
    @Operation(summary = "Подтверждение входа по 6-значному TOTP-коду или резервному коду")
    public AuthResponse verifyTwoFactor(@Valid @RequestBody VerifyTwoFactorRequest request) {
        return authService.verifyTwoFactor(request);
    }

    @GetMapping("/2fa/status")
    @Operation(summary = "Статус 2FA текущего пользователя и количество оставшихся резервных кодов")
    public TwoFactorStatusResponse getTwoFactorStatus(@AuthenticationPrincipal UserPrincipal principal) {
        return twoFactorAuthService.getStatus(principal.getId());
    }

    @PostMapping("/2fa/setup")
    @Operation(summary = "Инициализировать подключение 2FA: генерация Base32 секрета и QR-кода (Base64 PNG)")
    public TwoFactorSetupResponse setupTwoFactor(@AuthenticationPrincipal UserPrincipal principal) {
        return twoFactorAuthService.setup(principal.getId());
    }

    @PostMapping("/2fa/enable")
    @Operation(summary = "Подтвердить 6-значный TOTP-код, активировать 2FA и получить 6 резервных кодов")
    public TwoFactorEnableResponse enableTwoFactor(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TwoFactorCodeRequest request
    ) {
        return twoFactorAuthService.enable(principal.getId(), request.code());
    }

    @PostMapping("/2fa/disable")
    @Operation(summary = "Отключить 2FA (требуется пароль или действующий код подтверждения)")
    public Map<String, Object> disableTwoFactor(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestBody TwoFactorDisableRequest request
    ) {
        twoFactorAuthService.disable(principal.getId(), request);
        return Map.of("enabled", false, "message", "Двухфакторная аутентификация отключена.");
    }

    @GetMapping("/me")
    @Operation(summary = "Получить профиль текущего пользователя")
    public UserDto me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.getCurrentUser(principal.getId());
    }

    @PutMapping("/profile")
    @Operation(summary = "Обновить профиль и язык интерфейса")
    public UserDto updateProfile(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody UpdateProfileRequest request
    ) {
        return authService.updateProfile(principal.getId(), request);
    }

    @PostMapping("/change-password")
    @Operation(summary = "Сменить пароль пользователя")
    public Map<String, String> changePassword(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(principal.getId(), request);
        return Map.of("message", "Пароль успешно изменён.");
    }
}
