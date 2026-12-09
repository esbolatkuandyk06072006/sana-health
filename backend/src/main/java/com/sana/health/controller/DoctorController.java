package com.sana.health.controller;

import com.sana.health.dto.ClinicalDtos.DoctorDto;
import com.sana.health.dto.ClinicalDtos.TimeSlotDto;
import com.sana.health.service.DoctorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/doctors")
@Tag(name = "Doctors", description = "Каталог врачей, поиск по специальностям и генерация свободных слотов")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @GetMapping
    @Operation(summary = "Список врачей с поиском, фильтром по специальности, городу и клинике")
    public List<DoctorDto> listDoctors(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String specialty,
        @RequestParam(required = false) String city,
        @RequestParam(required = false) Long clinicId
    ) {
        return doctorService.listDoctors(q, specialty, city, clinicId);
    }

    @GetMapping("/{doctorId}")
    @Operation(summary = "Детальная карточка врача")
    public DoctorDto getDoctor(@PathVariable Long doctorId) {
        return doctorService.getDoctor(doctorId);
    }

    @GetMapping("/{doctorId}/slots")
    @Operation(summary = "Свободные временные слоты врача на выбранную дату")
    public List<TimeSlotDto> getSlots(
        @PathVariable Long doctorId,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return doctorService.getSlots(doctorId, date != null ? date : LocalDate.now());
    }
}
