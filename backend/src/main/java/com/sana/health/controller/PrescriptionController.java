package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.CreatePrescriptionRequest;
import com.sana.health.dto.ClinicalDtos.PrescriptionDto;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.PrescriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prescriptions")
@Tag(name = "Prescriptions & QR PDF", description = "Выписка рецептов/справок с Allergy Guard и генерацией PDF с QR-кодом")
public class PrescriptionController {

    private final PrescriptionService prescriptionService;

    public PrescriptionController(PrescriptionService prescriptionService) {
        this.prescriptionService = prescriptionService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Выписать рецепт или справку (автоматическая проверка Allergy Guard; 409 при конфликте)")
    public PrescriptionDto create(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreatePrescriptionRequest request
    ) {
        return prescriptionService.createPrescription(principal.getId(), request);
    }

    @GetMapping("/my")
    @Operation(summary = "Список рецептов и справок текущего пользователя")
    public List<PrescriptionDto> listMy(@AuthenticationPrincipal UserPrincipal principal) {
        return prescriptionService.listForUser(principal.getId(), principal.getRole());
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Скачать PDF-рецепт или справку со встроенным QR-кодом верификации")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        byte[] pdfBytes = prescriptionService.generatePdf(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename("sana-document-" + id + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdfBytes);
    }
}
