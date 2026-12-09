package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.AppointmentDto;
import com.sana.health.dto.ClinicalDtos.CreateAppointmentRequest;
import com.sana.health.entity.*;
import com.sana.health.exception.SlotAlreadyBookedException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.AppointmentRepository;
import com.sana.health.repository.DoctorProfileRepository;
import com.sana.health.repository.PaymentCardRepository;
import com.sana.health.repository.SupportTicketRepository;
import com.sana.health.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock private AppointmentRepository appointmentRepository;
    @Mock private DoctorProfileRepository doctorProfileRepository;
    @Mock private UserRepository userRepository;
    @Mock private QueueRealtimeService queueRealtimeService;
    @Mock private WalletService walletService;
    @Mock private SupportTicketRepository supportTicketRepository;
    @Mock private PaymentCardRepository paymentCardRepository;

    private AppointmentService appointmentService;
    private User patient;
    private DoctorProfile doctor;

    @BeforeEach
    void setUp() {
        appointmentService = new AppointmentService(
            appointmentRepository,
            doctorProfileRepository,
            userRepository,
            queueRealtimeService,
            walletService,
            supportTicketRepository,
            paymentCardRepository,
            new SanaMapper("http://localhost:8080")
        );

        patient = new User("p@sana.app", "hash", "Данияр Серикбаев", "+7700", Role.PATIENT, null);
        patient.setId(10L);

        User docUser = new User("d@sana.app", "hash", "Др. Айгерим", "+7701", Role.DOCTOR, null);
        docUser.setId(20L);

        doctor = new DoctorProfile();
        doctor.setId(5L);
        doctor.setUser(docUser);
        doctor.setSpecialty("Therapist");
        doctor.setSpecialtyRu("Терапевт");
        doctor.setSpecialtyKk("Терапевт");
        doctor.setRoomNumber("204");
        doctor.setWorkStartHour(9);
        doctor.setWorkEndHour(18);
        doctor.setSlotDurationMinutes(30);
    }

    @Test
    @DisplayName("Prevents double booking when time slot is already occupied")
    void shouldRejectDoubleBooking() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        LocalTime slot = LocalTime.of(11, 0);

        when(userRepository.findById(10L)).thenReturn(Optional.of(patient));
        when(doctorProfileRepository.findById(5L)).thenReturn(Optional.of(doctor));
        when(appointmentRepository.existsActiveSlot(5L, tomorrow, slot)).thenReturn(true);

        CreateAppointmentRequest req = new CreateAppointmentRequest(5L, tomorrow, slot, "Осмотр");

        assertThatThrownBy(() -> appointmentService.bookAppointment(10L, req))
            .isInstanceOf(SlotAlreadyBookedException.class)
            .hasMessageContaining("уже занят");

        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Books available slot for today, assigns live queue ticket, and broadcasts WebSocket event")
    void shouldBookTodaySlotAndAssignTicket() {
        LocalDate today = LocalDate.now();
        LocalTime slot = LocalTime.of(14, 0);

        when(userRepository.findById(10L)).thenReturn(Optional.of(patient));
        when(doctorProfileRepository.findById(5L)).thenReturn(Optional.of(doctor));
        when(appointmentRepository.existsActiveSlot(5L, today, slot)).thenReturn(false);
        when(appointmentRepository.findMaxQueueNumberForDate(today)).thenReturn(3);
        when(appointmentRepository.saveAndFlush(any(Appointment.class))).thenAnswer(inv -> {
            Appointment a = inv.getArgument(0);
            a.setId(99L);
            return a;
        });

        AppointmentDto dto = appointmentService.bookAppointment(
            10L, new CreateAppointmentRequest(5L, today, slot, "Температура")
        );

        assertThat(dto.id()).isEqualTo(99L);
        assertThat(dto.status()).isEqualTo(AppointmentStatus.CHECKED_IN);
        assertThat(dto.queueTicket()).isEqualTo("A-004");
        verify(queueRealtimeService).broadcastQueueUpdate(eq("APPOINTMENT_BOOKED"), any(), any());
    }
}
