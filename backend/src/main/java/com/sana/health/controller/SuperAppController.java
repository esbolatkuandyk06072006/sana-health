package com.sana.health.controller;

import com.sana.health.dto.SuperAppDtos.*;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.SuperAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "SuperApp Modules", description = "Банковские карты (Luhn), Дневник здоровья, Вызов на дом, Таблетница, Аптека с Allergy Guard, Паспорт eDensaulyq и Отзывы врачей")
public class SuperAppController {

    private final SuperAppService superAppService;

    public SuperAppController(SuperAppService superAppService) {
        this.superAppService = superAppService;
    }

    // --- Bank Cards ---
    @GetMapping("/cards")
    @Operation(summary = "Список привязанных банковских карт пользователя (только маска last4)")
    public List<PaymentCardDto> myCards(@AuthenticationPrincipal UserPrincipal principal) {
        return superAppService.listMyCards(principal.getId());
    }

    @PostMapping("/cards")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Привязать банковскую карту (проверка алгоритмом Луна, без сохранения CVV)")
    public PaymentCardDto addCard(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody AddCardRequest request
    ) {
        return superAppService.addCard(principal.getId(), request);
    }

    @PatchMapping("/cards/{id}/default")
    @Operation(summary = "Сделать карту основной для оплаты")
    public PaymentCardDto setDefaultCard(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return superAppService.setDefaultCard(principal.getId(), id);
    }

    @DeleteMapping("/cards/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Отвязать банковскую карту")
    public void deleteCard(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        superAppService.deleteCard(principal.getId(), id);
    }

    // --- Health Diary ---
    @GetMapping("/diary/metrics")
    @Operation(summary = "История измерений Дневника здоровья (АД, пульс, температура, сахар, вес)")
    public List<HealthMetricDto> myMetrics(@AuthenticationPrincipal UserPrincipal principal) {
        return superAppService.getMyMetrics(principal.getId());
    }

    @PostMapping("/diary/metrics")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить новое измерение в Дневник здоровья")
    public HealthMetricDto addMetric(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateHealthMetricRequest request
    ) {
        return superAppService.addMetric(principal.getId(), request);
    }

    // --- Home Visit (Doctor / Nurse) ---
    @GetMapping("/home-visits/my")
    @Operation(summary = "Мои вызовы врача и медсестры на дом")
    public List<HomeVisitDto> myHomeVisits(@AuthenticationPrincipal UserPrincipal principal) {
        return superAppService.myHomeVisits(principal.getId());
    }

    @PostMapping("/home-visits")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Вызвать врача или медсестру на дом (оплата картой или с баланса)")
    public HomeVisitDto createHomeVisit(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateHomeVisitRequest request
    ) {
        return superAppService.createHomeVisit(principal.getId(), request);
    }

    @PostMapping("/home-visits/{id}/cancel")
    @Operation(summary = "Отменить вызов на дом с возвратом средств")
    public HomeVisitDto cancelHomeVisit(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return superAppService.cancelHomeVisit(id, principal.getId());
    }

    // --- Medication Pillbox ---
    @GetMapping("/pillbox")
    @Operation(summary = "Расписание приёма лекарств (Таблетница)")
    public List<MedicationReminderDto> myPillbox(@AuthenticationPrincipal UserPrincipal principal) {
        return superAppService.getMyPillbox(principal.getId());
    }

    @PostMapping("/pillbox")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить препарат в Таблетницу")
    public MedicationReminderDto addMedication(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateMedicationRequest request
    ) {
        return superAppService.addMedication(principal.getId(), request);
    }

    @PatchMapping("/pillbox/{id}/toggle")
    @Operation(summary = "Отметить приём препарата сегодня")
    public MedicationReminderDto toggleMedication(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return superAppService.toggleMedication(principal.getId(), id);
    }

    @DeleteMapping("/pillbox/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить препарат из Таблетницы")
    public void deleteMedication(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        superAppService.deleteMedication(principal.getId(), id);
    }

    // --- Pharmacy Search + Allergy Guard ---
    @GetMapping("/pharmacy/search")
    @Operation(summary = "Поиск лекарств по аптекам города с проверкой Allergy Guard")
    public List<PharmacyOfferDto> searchPharmacy(
        @RequestParam(required = false) String city,
        @RequestParam(required = false) String q,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return superAppService.searchPharmacy(city, q, principal != null ? principal.getId() : null);
    }

    // --- eDensaulyq Health Passport ---
    @GetMapping("/passport")
    @Operation(summary = "Паспорт здоровья (прививки, электронные больничные, ОСМС, статус донорства)")
    public HealthPassportDto getPassport(@AuthenticationPrincipal UserPrincipal principal) {
        return superAppService.getHealthPassport(principal.getId());
    }

    // --- Doctor Reviews ---
    @GetMapping("/doctors/{doctorId}/reviews")
    @Operation(summary = "Отзывы пациентов о враче")
    public List<DoctorReviewDto> getReviews(@PathVariable Long doctorId) {
        return superAppService.getDoctorReviews(doctorId);
    }

    @PostMapping("/doctors/{doctorId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Оставить отзыв о враче")
    public DoctorReviewDto addReview(
        @PathVariable Long doctorId,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateDoctorReviewRequest request
    ) {
        return superAppService.addDoctorReview(doctorId, principal.getId(), request);
    }
}
