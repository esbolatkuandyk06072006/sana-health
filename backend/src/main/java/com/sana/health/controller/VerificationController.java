package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.VerifyDocumentDto;
import com.sana.health.service.PrescriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/verify")
@Tag(name = "Public QR Verification", description = "Публичная проверка подлинности рецептов и справок по QR-коду")
public class VerificationController {

    private final PrescriptionService prescriptionService;

    public VerificationController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/{verificationCode}")
    @Operation(summary = "Проверить подлинность электронного рецепта или справки (без авторизации)")
    public VerifyDocumentDto verify(@PathVariable String verificationCode) {
        return prescriptionService.verifyByCode(verificationCode);
    }
}
