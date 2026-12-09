package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.AppointmentDto;
import com.sana.health.dto.ClinicalDtos.CreateAppointmentRequest;
import com.sana.health.dto.ClinicalDtos.UpdateAppointmentStatusRequest;
import com.sana.health.entity.*;
import com.sana.health.exception.BadRequestException;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.exception.SlotAlreadyBookedException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.AppointmentRepository;
import com.sana.health.repository.DoctorProfileRepository;
import com.sana.health.repository.PaymentCardRepository;
import com.sana.health.repository.SupportTicketRepository;
import com.sana.health.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final UserRepository userRepository;
    private final QueueRealtimeService queueRealtimeService;
    private final WalletService walletService;
    private final SupportTicketRepository supportTicketRepository;
    private final PaymentCardRepository paymentCardRepository;
    private final SanaMapper mapper;

    public AppointmentService(
        AppointmentRepository appointmentRepository,
        DoctorProfileRepository doctorProfileRepository,
        UserRepository userRepository,
        QueueRealtimeService queueRealtimeService,
        WalletService walletService,
        SupportTicketRepository supportTicketRepository,
        PaymentCardRepository paymentCardRepository,
        SanaMapper mapper
    ) {
        this.appointmentRepository = appointmentRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.userRepository = userRepository;
        this.queueRealtimeService = queueRealtimeService;
        this.walletService = walletService;
        this.supportTicketRepository = supportTicketRepository;
        this.paymentCardRepository = paymentCardRepository;
        this.mapper = mapper;
    }

    @Transactional
    public AppointmentDto bookAppointment(Long patientId, CreateAppointmentRequest req) {
        User patient = userRepository.findById(patientId)
            .orElseThrow(() -> new ResourceNotFoundException("Пациент не найден."));
        DoctorProfile doctor = doctorProfileRepository.findById(req.doctorId())
            .orElseThrow(() -> new ResourceNotFoundException("Врач не найден."));

        LocalTime startTime = req.startTime();
        LocalTime workStart = LocalTime.of(doctor.getWorkStartHour(), 0);
        LocalTime workEnd = LocalTime.of(doctor.getWorkEndHour(), 0);
        if (startTime.isBefore(workStart) || !startTime.isBefore(workEnd)) {
            throw new BadRequestException("Выбранное время выходит за пределы рабочего расписания врача.");
        }

        if (appointmentRepository.existsActiveSlot(doctor.getId(), req.appointmentDate(), startTime)) {
            throw new SlotAlreadyBookedException("Выбранный слот (" + req.appointmentDate() + " " + startTime + ") уже занят другим пациентом.");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(req.appointmentDate());
        appointment.setStartTime(startTime);
        appointment.setEndTime(startTime.plusMinutes(doctor.getSlotDurationMinutes()));
        appointment.setReason(req.reason() != null && !req.reason().isBlank() ? req.reason().trim() : "Плановая консультация");

        // Automatically assign queue ticket if booked for today
        if (req.appointmentDate().isEqual(LocalDate.now())) {
            int nextNum = appointmentRepository.findMaxQueueNumberForDate(LocalDate.now()) + 1;
            appointment.setStatus(AppointmentStatus.CHECKED_IN);
            appointment.setQueueNumber(nextNum);
            appointment.setQueueTicket(formatTicket(doctor.getRoomNumber(), nextNum));
        } else {
            appointment.setStatus(AppointmentStatus.SCHEDULED);
        }

        // Bank Card OR Sana Balance escrow payment (HOLD until visit confirmed)
        if (req.cardId() != null && doctor.getConsultationFee() > 0) {
            PaymentCard card = paymentCardRepository.findById(req.cardId())
                .orElseThrow(() -> new ResourceNotFoundException("Выбранная банковская карта не найдена."));
            if (!card.getUser().getId().equals(patientId)) {
                throw new AccessDeniedException("Нельзя оплачивать чужой картой.");
            }
            appointment.setPaidAmount(doctor.getConsultationFee());
            appointment.setPaymentStatus("HELD");
        } else if (Boolean.TRUE.equals(req.payWithWallet()) && doctor.getConsultationFee() > 0) {
            walletService.holdPayment(
                patientId,
                doctor.getConsultationFee(),
                "Резерв оплаты приёма: " + doctor.getUser().getFullName() + " (" + req.appointmentDate() + ")",
                "APPT-HOLD-" + doctor.getId() + "-" + System.currentTimeMillis()
            );
            appointment.setPaidAmount(doctor.getConsultationFee());
            appointment.setPaymentStatus("HELD");
        }

        Appointment saved = appointmentRepository.saveAndFlush(appointment);

        queueRealtimeService.notifyUser(
            patient,
            "Запись подтверждена",
            "Вы записаны к " + doctor.getUser().getFullName() + " на " + saved.getAppointmentDate() + " в " + saved.getStartTime()
                + (saved.getQueueTicket() != null ? " (талон " + saved.getQueueTicket() + ")" : ""),
            "APPOINTMENT_CONFIRMED"
        );
        queueRealtimeService.broadcastQueueUpdate("APPOINTMENT_BOOKED", saved, "Новая запись в расписании");

        return mapper.toAppointmentDto(saved);
    }

    public List<AppointmentDto> getMyAppointments(Long userId, Role role) {
        if (role == Role.DOCTOR) {
            DoctorProfile doctor = doctorProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Профиль врача не найден."));
            return appointmentRepository.findByDoctorIdOrderByAppointmentDateAscStartTimeAsc(doctor.getId())
                .stream().map(mapper::toAppointmentDto).toList();
        }
        if (role == Role.ADMIN) {
            return appointmentRepository.findAll().stream().map(mapper::toAppointmentDto).toList();
        }
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDescStartTimeDesc(userId)
            .stream().map(mapper::toAppointmentDto).toList();
    }

    public List<AppointmentDto> getLiveQueue() {
        List<Appointment> todayQueue = appointmentRepository.findByAppointmentDateAndStatusInOrderByQueueNumberAscStartTimeAsc(
            LocalDate.now(),
            List.of(AppointmentStatus.IN_PROGRESS, AppointmentStatus.CHECKED_IN, AppointmentStatus.SCHEDULED)
        );
        return todayQueue.stream().map(mapper::toAppointmentDto).toList();
    }

    @Transactional
    public AppointmentDto checkIn(Long appointmentId, Long requesterId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        if (appt.getStatus() == AppointmentStatus.CANCELLED || appt.getStatus() == AppointmentStatus.COMPLETED) {
            throw new BadRequestException("Невозможно отметиться в очереди для завершённой или отменённой записи.");
        }
        if (appt.getQueueNumber() == null) {
            int nextNum = appointmentRepository.findMaxQueueNumberForDate(appt.getAppointmentDate()) + 1;
            appt.setQueueNumber(nextNum);
            appt.setQueueTicket(formatTicket(appt.getDoctor().getRoomNumber(), nextNum));
        }
        appt.setStatus(AppointmentStatus.CHECKED_IN);
        Appointment saved = appointmentRepository.saveAndFlush(appt);
        queueRealtimeService.broadcastQueueUpdate(
            "PATIENT_CHECKED_IN",
            saved,
            "Пациент " + saved.getPatient().getFullName() + " встал в живую очередь (" + saved.getQueueTicket() + ")"
        );
        return mapper.toAppointmentDto(saved);
    }

    @Transactional
    public AppointmentDto callPatient(Long appointmentId, Long doctorUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        if (appt.getQueueNumber() == null) {
            int nextNum = appointmentRepository.findMaxQueueNumberForDate(appt.getAppointmentDate()) + 1;
            appt.setQueueNumber(nextNum);
            appt.setQueueTicket(formatTicket(appt.getDoctor().getRoomNumber(), nextNum));
        }
        appt.setStatus(AppointmentStatus.IN_PROGRESS);
        Appointment saved = appointmentRepository.saveAndFlush(appt);

        String callMessage = "Талон " + saved.getQueueTicket() + " приглашается в кабинет "
            + saved.getDoctor().getRoomNumber() + " (" + saved.getDoctor().getUser().getFullName() + ")";

        queueRealtimeService.notifyUser(saved.getPatient(), "Вас приглашает врач!", callMessage, "QUEUE_CALLED");
        queueRealtimeService.broadcastQueueUpdate("PATIENT_CALLED", saved, callMessage);

        return mapper.toAppointmentDto(saved);
    }

    @Transactional
    public AppointmentDto updateStatus(Long appointmentId, UpdateAppointmentStatusRequest req) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        appt.setStatus(req.status());
        if (req.doctorNotes() != null) {
            appt.setDoctorNotes(req.doctorNotes());
        }
        Appointment saved = appointmentRepository.saveAndFlush(appt);
        String msg = switch (req.status()) {
            case IN_PROGRESS -> "Приём начался (каб. " + saved.getDoctor().getRoomNumber() + ")";
            case COMPLETED -> "Приём завершён. Результаты добавлены в медкарту.";
            case CANCELLED -> "Запись отменена.";
            case CHECKED_IN -> "Пациент в живой очереди.";
            default -> "Статус записи обновлён.";
        };
        queueRealtimeService.broadcastQueueUpdate("STATUS_UPDATED", saved, msg);
        if (req.status() == AppointmentStatus.COMPLETED) {
            queueRealtimeService.notifyUser(saved.getPatient(), "Приём завершён", msg, "APPOINTMENT_COMPLETED");
        }
        return mapper.toAppointmentDto(saved);
    }

    @Transactional
    public AppointmentDto cancelAppointment(Long appointmentId, Long requesterId, Role role) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        if (role == Role.PATIENT && !appt.getPatient().getId().equals(requesterId)) {
            throw new AccessDeniedException("Вы можете отменять только свои записи.");
        }
        appt.setStatus(AppointmentStatus.CANCELLED);
        if ("HELD".equals(appt.getPaymentStatus()) && appt.getPaidAmount() > 0) {
            walletService.refund(
                appt.getPatient().getId(),
                appt.getPaidAmount(),
                "Возврат за отмену приёма: " + appt.getDoctor().getUser().getFullName(),
                "APPT-REFUND-" + appt.getId()
            );
            appt.setPaymentStatus("REFUNDED");
        }
        Appointment saved = appointmentRepository.saveAndFlush(appt);
        queueRealtimeService.broadcastQueueUpdate("APPOINTMENT_CANCELLED", saved, "Запись отменена");
        return mapper.toAppointmentDto(saved);
    }

    @Transactional
    public AppointmentDto confirmVisitByPatient(Long appointmentId, Long requesterId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        if (!appt.getPatient().getId().equals(requesterId)) {
            throw new AccessDeniedException("Вы можете подтверждать только свои приёмы.");
        }
        appt.setVisitVerificationStatus("CONFIRMED_BY_PATIENT");
        if ("HELD".equals(appt.getPaymentStatus()) && appt.getPaidAmount() > 0) {
            walletService.confirmPayment(
                requesterId,
                appt.getPaidAmount(),
                "Подтверждена оплата приёма: " + appt.getDoctor().getUser().getFullName(),
                "APPT-CONFIRMED-" + appt.getId()
            );
            appt.setPaymentStatus("CONFIRMED");
        }
        Appointment saved = appointmentRepository.saveAndFlush(appt);
        queueRealtimeService.notifyUser(
            appt.getPatient(),
            "Визит подтверждён",
            "Спасибо! Вы подтвердили факт приёма у " + appt.getDoctor().getUser().getFullName() + ".",
            "VISIT_CONFIRMED"
        );
        return mapper.toAppointmentDto(saved);
    }

    @Transactional
    public AppointmentDto disputeVisitByPatient(Long appointmentId, Long requesterId, String reason) {
        Appointment appt = appointmentRepository.findById(appointmentId)
            .orElseThrow(() -> new ResourceNotFoundException("Запись не найдена."));
        if (!appt.getPatient().getId().equals(requesterId)) {
            throw new AccessDeniedException("Вы можете оспаривать только свои приёмы.");
        }
        appt.setVisitVerificationStatus("DISPUTED_BY_PATIENT");
        appt.setDisputeReason(reason != null ? reason.trim() : "Пациент сообщил, что не был на приёме");

        if ("HELD".equals(appt.getPaymentStatus()) && appt.getPaidAmount() > 0) {
            walletService.refund(
                requesterId,
                appt.getPaidAmount(),
                "Возврат по жалобе (защита от приписок): " + appt.getDoctor().getUser().getFullName(),
                "APPT-DISPUTE-" + appt.getId()
            );
            appt.setPaymentStatus("REFUNDED");
        }
        supportTicketRepository.save(new SupportTicket(
            appt.getPatient(),
            "Жалоба на фиктивный приём (Защита от приписок) #" + appt.getId(),
            "Врач: " + appt.getDoctor().getUser().getFullName() + " (" + appt.getAppointmentDate() + "). Причина: " + appt.getDisputeReason()
        ));
        Appointment saved = appointmentRepository.saveAndFlush(appt);
        queueRealtimeService.notifyUser(
            appt.getPatient(),
            "Жалоба принята (Защита от приписок)",
            "Обращение по записи #" + appt.getId() + " зарегистрировано. Зарезервированные средства возвращены в Кошелёк.",
            "VISIT_DISPUTED"
        );
        return mapper.toAppointmentDto(saved);
    }

    private String formatTicket(String roomNumber, int queueNumber) {
        String prefix = (roomNumber != null && !roomNumber.isBlank()) ? "A" : "S";
        return String.format("%s-%03d", prefix, queueNumber);
    }
}
