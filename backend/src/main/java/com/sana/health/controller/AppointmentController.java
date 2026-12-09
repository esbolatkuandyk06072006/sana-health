package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.dto.PlatformDtos.DisputeVisitRequest;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/appointments")
@Tag(name = "Appointments", description = "Умная запись на приём с защитой от двойного бронирования (@Transactional + @Version)")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Записаться на приём к врачу")
    public AppointmentDto book(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateAppointmentRequest request
    ) {
        return appointmentService.bookAppointment(principal.getId(), request);
    }

    @GetMapping("/my")
    @Operation(summary = "Получить записи текущего пользователя (пациента, врача или админа)")
    public List<AppointmentDto> myAppointments(@AuthenticationPrincipal UserPrincipal principal) {
        return appointmentService.getMyAppointments(principal.getId(), principal.getRole());
    }

    @PostMapping("/{id}/check-in")
    @Operation(summary = "Отметиться в живой очереди и получить талон")
    public AppointmentDto checkIn(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return appointmentService.checkIn(id, principal.getId());
    }

    @PostMapping("/{id}/call")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Пригласить пациента в кабинет (мгновенное WebSocket-уведомление)")
    public AppointmentDto callPatient(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return appointmentService.callPatient(id, principal.getId());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Обновить статус приёма и врачебную заметку")
    public AppointmentDto updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody UpdateAppointmentStatusRequest request
    ) {
        return appointmentService.updateStatus(id, request);
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Отменить запись на приём (с автовозвратом средств в Кошелёк)")
    public AppointmentDto cancel(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return appointmentService.cancelAppointment(id, principal.getId(), principal.getRole());
    }

    @PostMapping("/{id}/confirm-visit")
    @Operation(summary = "Подтвердить, что пациент действительно был на приёме (защита оплаты)")
    public AppointmentDto confirmVisit(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return appointmentService.confirmVisitByPatient(id, principal.getId());
    }

    @PostMapping("/{id}/dispute-visit")
    @Operation(summary = "Пожаловаться на фиктивный приём (защита от приписок + возврат оплаты)")
    public AppointmentDto disputeVisit(
        @PathVariable Long id,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody DisputeVisitRequest request
    ) {
        return appointmentService.disputeVisitByPatient(id, principal.getId(), request.reason());
    }
}
