package com.sana.health.service;

import com.sana.health.dto.PlatformDtos.WalletDto;
import com.sana.health.dto.PlatformDtos.WalletTransactionDto;
import com.sana.health.entity.User;
import com.sana.health.entity.Wallet;
import com.sana.health.entity.WalletTransaction;
import com.sana.health.entity.WalletTransactionType;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.UserRepository;
import com.sana.health.repository.WalletRepository;
import com.sana.health.repository.WalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class WalletService {

    public static final long DEFAULT_DEMO_BALANCE = 50000L;

    private final WalletRepository walletRepository;
    private final WalletTransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public WalletService(
        WalletRepository walletRepository,
        WalletTransactionRepository transactionRepository,
        UserRepository userRepository
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Wallet getOrCreateWallet(Long userId) {
        return walletRepository.findByUserId(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден."));
            Wallet wallet = walletRepository.save(new Wallet(user, DEFAULT_DEMO_BALANCE));
            transactionRepository.save(new WalletTransaction(
                wallet,
                WalletTransactionType.TOP_UP,
                DEFAULT_DEMO_BALANCE,
                "Стартовое пополнение Кошелька Sana",
                "INIT-" + user.getId()
            ));
            return wallet;
        });
    }

    @Transactional
    public WalletDto getWalletDto(Long userId) {
        Wallet wallet = getOrCreateWallet(userId);
        List<WalletTransactionDto> txs = transactionRepository.findByWalletIdOrderByCreatedAtDesc(wallet.getId())
            .stream().map(this::toTxDto).toList();
        return new WalletDto(wallet.getId(), wallet.getBalance(), "₸", wallet.getUpdatedAt(), txs);
    }

    @Transactional
    public WalletDto topUp(Long userId, long amount, String note) {
        if (amount <= 0) {
            throw new BadRequestException("Сумма пополнения должна быть больше 0 ₸.");
        }
        if (amount > 5_000_000L) {
            throw new BadRequestException("Максимальная сумма одного пополнения — 5 000 000 ₸.");
        }
        Wallet wallet = getOrCreateWallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setUpdatedAt(Instant.now());
        walletRepository.save(wallet);

        String desc = (note != null && !note.isBlank()) ? note.trim() : "Пополнение Кошелька Sana";
        transactionRepository.save(new WalletTransaction(
            wallet, WalletTransactionType.TOP_UP, amount, desc, "TOPUP-" + System.currentTimeMillis()
        ));
        return getWalletDto(userId);
    }

    @Transactional
    public void holdPayment(Long userId, long amount, String description, String referenceCode) {
        if (amount <= 0) {
            throw new BadRequestException("Сумма оплаты должна быть больше 0 ₸.");
        }
        Wallet wallet = getOrCreateWallet(userId);
        if (wallet.getBalance() < amount) {
            throw new BadRequestException(
                "Недостаточно средств в Кошельке. Доступно: " + wallet.getBalance() + " ₸, требуется: " + amount + " ₸."
            );
        }
        wallet.setBalance(wallet.getBalance() - amount);
        wallet.setUpdatedAt(Instant.now());
        walletRepository.save(wallet);

        transactionRepository.save(new WalletTransaction(
            wallet, WalletTransactionType.HOLD_PAYMENT, amount, description, referenceCode
        ));
    }

    @Transactional
    public void confirmPayment(Long userId, long amount, String description, String referenceCode) {
        Wallet wallet = getOrCreateWallet(userId);
        transactionRepository.save(new WalletTransaction(
            wallet, WalletTransactionType.CONFIRMED_PAYMENT, amount, description, referenceCode
        ));
    }

    @Transactional
    public void refund(Long userId, long amount, String description, String referenceCode) {
        if (amount <= 0) return;
        Wallet wallet = getOrCreateWallet(userId);
        wallet.setBalance(wallet.getBalance() + amount);
        wallet.setUpdatedAt(Instant.now());
        walletRepository.save(wallet);

        transactionRepository.save(new WalletTransaction(
            wallet, WalletTransactionType.REFUND, amount, description, referenceCode
        ));
    }

    private WalletTransactionDto toTxDto(WalletTransaction tx) {
        return new WalletTransactionDto(
            tx.getId(),
            tx.getType(),
            tx.getAmount(),
            tx.getDescription(),
            tx.getReferenceCode(),
            tx.getCreatedAt()
        );
    }
}
