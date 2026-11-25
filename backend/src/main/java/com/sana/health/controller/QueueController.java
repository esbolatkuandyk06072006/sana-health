package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.AppointmentDto;
import com.sana.health.dto.ClinicalDtos.NotificationDto;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.AppointmentService;
import com.sana.health.service.QueueRealtimeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/queue")
@Tag(name = "Live Queue & Notifications", description = "Живая очередь клиники и уведомления в реальном времени (STOMP WebSocket)")
public class QueueController {

    private final AppointmentService appointmentService;
    private final QueueRealtimeService queueRealtimeService;

    public QueueController(AppointmentService appointmentService, QueueRealtimeService queueRealtimeService) {
        this.appointmentService = appointmentService;
        this.queueRealtimeService = queueRealtimeService;
    }

    @GetMapping("/live")
    @Operation(summary = "Актуальное табло живой очереди на сегодня")
    public List<AppointmentDto> liveQueue() {
        return appointmentService.getLiveQueue();
    }

    @GetMapping("/notifications")
    @Operation(summary = "Список уведомлений текущего пользователя")
    public List<NotificationDto> myNotifications(@AuthenticationPrincipal UserPrincipal principal) {
        return queueRealtimeService.getUserNotifications(principal.getId());
    }

    @PostMapping("/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Отметить все уведомления прочитанными")
    public void markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        queueRealtimeService.markAllRead(principal.getId());
    }
}
