package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.NotificationDto;
import com.sana.health.dto.ClinicalDtos.QueueEventDto;
import com.sana.health.entity.Appointment;
import com.sana.health.entity.NotificationEvent;
import com.sana.health.entity.User;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.NotificationRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class QueueRealtimeService {

    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationRepository notificationRepository;
    private final SanaMapper mapper;

    public QueueRealtimeService(
        SimpMessagingTemplate messagingTemplate,
        NotificationRepository notificationRepository,
        SanaMapper mapper
    ) {
        this.messagingTemplate = messagingTemplate;
        this.notificationRepository = notificationRepository;
        this.mapper = mapper;
    }

    public void broadcastQueueUpdate(String eventType, Appointment appointment, String message) {
        QueueEventDto event = new QueueEventDto(
            eventType,
            appointment.getId(),
            appointment.getPatient().getId(),
            appointment.getPatient().getFullName(),
            appointment.getDoctor().getId(),
            appointment.getDoctor().getUser().getFullName(),
            appointment.getDoctor().getRoomNumber(),
            appointment.getQueueTicket(),
            appointment.getQueueNumber(),
            appointment.getStatus(),
            message,
            Instant.now()
        );
        messagingTemplate.convertAndSend("/topic/queue", event);
        messagingTemplate.convertAndSend("/topic/patient/" + appointment.getPatient().getId(), event);
        messagingTemplate.convertAndSend("/topic/doctor/" + appointment.getDoctor().getUser().getId(), event);
    }

    public void notifyUser(User recipient, String title, String message, String type) {
        NotificationEvent saved = notificationRepository.save(new NotificationEvent(recipient, title, message, type));
        NotificationDto dto = mapper.toNotificationDto(saved);
        messagingTemplate.convertAndSend("/topic/notifications/" + recipient.getId(), dto);
    }

    public List<NotificationDto> getUserNotifications(Long userId) {
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId).stream()
            .map(mapper::toNotificationDto)
            .toList();
    }

    public void markAllRead(Long userId) {
        List<NotificationEvent> list = notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
        list.forEach(n -> n.setReadFlag(true));
        notificationRepository.saveAll(list);
    }
}
