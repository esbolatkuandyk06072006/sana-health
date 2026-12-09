package com.sana.health.controller;

import com.sana.health.dto.PlatformDtos.ClinicDto;
import com.sana.health.entity.ClinicType;
import com.sana.health.service.ClinicService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/clinics")
@Tag(name = "Clinics & Cities", description = "Города Казахстана, платные клиники (PAID) и государственные поликлиники ОСМС (FREE_OSMS)")
public class ClinicController {

    private final ClinicService clinicService;

    public ClinicController(ClinicService clinicService) {
        this.clinicService = clinicService;
    }

    @GetMapping("/cities")
    @Operation(summary = "Список поддерживаемых городов РК")
    public List<String> listCities() {
        return clinicService.listCities();
    }

    @GetMapping
    @Operation(summary = "Список клиник с фильтром по городу и типу (PAID / FREE_OSMS)")
    public List<ClinicDto> listClinics(
        @RequestParam(required = false) String city,
        @RequestParam(required = false) ClinicType type
    ) {
        return clinicService.listClinics(city, type);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Карточка клиники")
    public ClinicDto getClinic(@PathVariable Long id) {
        return clinicService.getClinic(id);
    }
}
