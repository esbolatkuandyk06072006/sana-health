package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.AdminStatsDto;
import com.sana.health.entity.AppointmentStatus;
import com.sana.health.entity.Role;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.AppointmentRepository;
import com.sana.health.repository.DoctorProfileRepository;
import com.sana.health.repository.PrescriptionRepository;
import com.sana.health.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final SanaMapper mapper;

    public AdminService(
        UserRepository userRepository,
        DoctorProfileRepository doctorProfileRepository,
        AppointmentRepository appointmentRepository,
        PrescriptionRepository prescriptionRepository,
        SanaMapper mapper
    ) {
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.mapper = mapper;
    }

    public AdminStatsDto getClinicStats() {
        long totalPatients = userRepository.countByRole(Role.PATIENT);
        long totalDoctors = doctorProfileRepository.count();
        long totalAppointments = appointmentRepository.count();
        long activeQueue = appointmentRepository.findByAppointmentDateAndStatusInOrderByQueueNumberAscStartTimeAsc(
            LocalDate.now(), List.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS)
        ).size();
        long totalPrescriptions = prescriptionRepository.count();
        long completedVisits = appointmentRepository.countByStatus(AppointmentStatus.COMPLETED);

        var recentAppts = appointmentRepository.findAll().stream()
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .limit(12)
            .map(mapper::toAppointmentDto)
            .toList();

        var recentRx = prescriptionRepository.findAllByOrderByIssuedAtDesc().stream()
            .limit(12)
            .map(mapper::toPrescriptionDto)
            .toList();

        return new AdminStatsDto(
            totalPatients,
            totalDoctors,
            totalAppointments,
            activeQueue,
            totalPrescriptions,
            completedVisits,
            recentAppts,
            recentRx
        );
    }
}
