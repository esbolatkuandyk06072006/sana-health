package com.sana.health.controller;

import com.sana.health.dto.PlatformDtos.TopUpWalletRequest;
import com.sana.health.dto.PlatformDtos.WalletDto;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.WalletService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/wallet")
@Tag(name = "Sana Wallet", description = "Кошелёк в тенге (₸) без бонусов: пополнение, эскроу-резерв оплаты и мгновенный возврат")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    @GetMapping
    @Operation(summary = "Баланс и история транзакций Кошелька")
    public WalletDto getWallet(@AuthenticationPrincipal UserPrincipal principal) {
        return walletService.getWalletDto(principal.getId());
    }

    @PostMapping("/top-up")
    @Operation(summary = "Пополнить баланс Кошелька в тенге")
    public WalletDto topUp(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody TopUpWalletRequest request
    ) {
        return walletService.topUp(principal.getId(), request.amount(), request.note());
    }
}
