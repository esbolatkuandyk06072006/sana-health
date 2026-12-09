package com.sana.health.service;

import com.sana.health.dto.ClinicalDtos.DoctorDto;
import com.sana.health.dto.ClinicalDtos.TimeSlotDto;
import com.sana.health.entity.Appointment;
import com.sana.health.entity.AppointmentStatus;
import com.sana.health.entity.DoctorProfile;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.repository.AppointmentRepository;
import com.sana.health.repository.DoctorProfileRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorProfileRepository doctorProfileRepository;
    private final AppointmentRepository appointmentRepository;
    private final SanaMapper mapper;

    public DoctorService(
        DoctorProfileRepository doctorProfileRepository,
        AppointmentRepository appointmentRepository,
        SanaMapper mapper
    ) {
        this.doctorProfileRepository = doctorProfileRepository;
        this.appointmentRepository = appointmentRepository;
        this.mapper = mapper;
    }

    public List<DoctorDto> listDoctors(String query, String specialty) {
        return listDoctors(query, specialty, null, null);
    }

    public List<DoctorDto> listDoctors(String query, String specialty, String city, Long clinicId) {
        List<DoctorProfile> doctors;
        if (query != null && !query.isBlank()) {
            doctors = doctorProfileRepository.searchDoctors(query.trim());
        } else if (specialty != null && !specialty.isBlank() && !"ALL".equalsIgnoreCase(specialty)) {
            doctors = doctorProfileRepository.findBySpecialtyIgnoreCaseOrderByRatingDesc(specialty.trim());
        } else {
            doctors = doctorProfileRepository.findByAvailableTrueOrderByRatingDesc();
        }
        if (city != null && !city.isBlank() && !"ALL".equalsIgnoreCase(city)) {
            String targetCity = city.trim();
            doctors = doctors.stream()
                .filter(d -> d.getCity().equalsIgnoreCase(targetCity))
                .toList();
        }
        if (clinicId != null) {
            doctors = doctors.stream()
                .filter(d -> d.getClinic() != null && clinicId.equals(d.getClinic().getId()))
                .toList();
        }
        return doctors.stream().map(this::enrichWithNextSlot).toList();
    }

    public DoctorDto getDoctor(Long doctorId) {
        DoctorProfile doctor = doctorProfileRepository.findById(doctorId)
            .orElseThrow(() -> new ResourceNotFoundException("Врач не найден."));
        return enrichWithNextSlot(doctor);
    }

    public List<TimeSlotDto> getSlots(Long doctorId, LocalDate date) {
        DoctorProfile doctor = doctorProfileRepository.findById(doctorId)
            .orElseThrow(() -> new ResourceNotFoundException("Врач не найден."));
        return computeSlots(doctor, date);
    }

    public Optional<TimeSlotDto> findNearestAvailableSlot(DoctorProfile doctor) {
        LocalDate today = LocalDate.now();
        for (int offset = 0; offset <= 7; offset++) {
            LocalDate date = today.plusDays(offset);
            List<TimeSlotDto> slots = computeSlots(doctor, date);
            Optional<TimeSlotDto> first = slots.stream().filter(TimeSlotDto::available).findFirst();
            if (first.isPresent()) {
                return first;
            }
        }
        return Optional.empty();
    }

    private DoctorDto enrichWithNextSlot(DoctorProfile doctor) {
        Optional<TimeSlotDto> nearest = findNearestAvailableSlot(doctor);
        String nextDate = nearest.map(s -> s.date().toString()).orElse(LocalDate.now().plusDays(1).toString());
        String nextTime = nearest.map(s -> s.startTime().format(TIME_FMT)).orElse("09:00");
        return mapper.toDoctorDto(doctor, nextDate, nextTime);
    }

    private List<TimeSlotDto> computeSlots(DoctorProfile doctor, LocalDate date) {
        List<Appointment> existing = appointmentRepository.findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(doctor.getId(), date);
        Set<LocalTime> bookedTimes = existing.stream()
            .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED)
            .map(Appointment::getStartTime)
            .collect(Collectors.toSet());

        List<TimeSlotDto> result = new ArrayList<>();
        LocalTime cursor = LocalTime.of(doctor.getWorkStartHour(), 0);
        LocalTime end = LocalTime.of(doctor.getWorkEndHour(), 0);
        int step = Math.max(15, doctor.getSlotDurationMinutes());
        LocalDate today = LocalDate.now();
        LocalTime nowCutoff = LocalTime.now().plusMinutes(10);

        while (cursor.plusMinutes(step).compareTo(end) <= 0) {
            boolean isPast = date.isBefore(today) || (date.isEqual(today) && cursor.isBefore(nowCutoff));
            boolean available = !isPast && !bookedTimes.contains(cursor);
            result.add(new TimeSlotDto(date, cursor, cursor.plusMinutes(step), available));
            cursor = cursor.plusMinutes(step);
        }
        return result;
    }
}
