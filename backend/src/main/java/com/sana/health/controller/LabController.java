package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.LabResultDto;
import com.sana.health.dto.PlatformDtos.CreateLabOrderRequest;
import com.sana.health.dto.PlatformDtos.LabOrderDto;
import com.sana.health.dto.PlatformDtos.LabTestDto;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.LabService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/labs")
@Tag(name = "Labs & Diagnostics", description = "Каталог анализов (кровь, моча, кал, слюна, диагностика), заказы с Кошелька и результаты с PDF+QR")
public class LabController {

    private final LabService labService;

    public LabController(LabService labService) {
        this.labService = labService;
    }

    @GetMapping("/catalog")
    @Operation(summary = "Публичный каталог анализов с ценами, сроками и памяткой подготовки")
    public List<LabTestDto> listCatalog(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String q
    ) {
        return labService.listCatalog(category, q);
    }

    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Заказать платный анализ с оплатой из Кошелька Sana")
    public LabOrderDto orderLab(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateLabOrderRequest request
    ) {
        return labService.orderLabTest(principal.getId(), request);
    }

    @GetMapping("/orders/my")
    @Operation(summary = "Мои заказы анализов")
    public List<LabOrderDto> myOrders(@AuthenticationPrincipal UserPrincipal principal) {
        return labService.getMyOrders(principal.getId());
    }

    @PostMapping("/orders/{id}/cancel")
    @Operation(summary = "Отменить заказ анализа с мгновенным возвратом в Кошелёк")
    public LabOrderDto cancelOrder(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return labService.cancelOrder(id, principal.getId(), principal.getRole());
    }

    @GetMapping("/results/my")
    @Operation(summary = "Мои результаты анализов (Кровь, Моча, Кал, Слюна)")
    public List<LabResultDto> myResults(@AuthenticationPrincipal UserPrincipal principal) {
        return labService.getMyResults(principal.getId());
    }

    @GetMapping("/results/{id}/pdf")
    @Operation(summary = "Скачать официальный PDF-протокол анализа с QR-кодом")
    public ResponseEntity<byte[]> downloadResultPdf(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        byte[] pdf = labService.generateLabResultPdf(id, principal.getId(), principal.getRole());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"sana-lab-result-" + id + ".pdf\"")
            .body(pdf);
    }
}
