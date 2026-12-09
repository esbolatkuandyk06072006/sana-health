package com.sana.health.service;

import com.sana.health.dto.PlatformDtos.ClinicDto;
import com.sana.health.entity.Clinic;
import com.sana.health.entity.ClinicType;
import com.sana.health.exception.ResourceNotFoundException;
import com.sana.health.repository.ClinicRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ClinicService {

    public static final List<String> SUPPORTED_CITIES = List.of(
        "Алматы", "Астана", "Шымкент", "Тараз", "Караганда", "Актобе"
    );

    private final ClinicRepository clinicRepository;

    public ClinicService(ClinicRepository clinicRepository) {
        this.clinicRepository = clinicRepository;
    }

    public List<String> listCities() {
        return SUPPORTED_CITIES;
    }

    public List<ClinicDto> listClinics(String city, ClinicType type) {
        List<Clinic> clinics;
        boolean hasCity = city != null && !city.isBlank() && !"ALL".equalsIgnoreCase(city);
        if (hasCity && type != null) {
            clinics = clinicRepository.findByCityIgnoreCaseAndTypeOrderByRatingDesc(city.trim(), type);
        } else if (hasCity) {
            clinics = clinicRepository.findByCityIgnoreCaseOrderByRatingDesc(city.trim());
        } else if (type != null) {
            clinics = clinicRepository.findByTypeOrderByRatingDesc(type);
        } else {
            clinics = clinicRepository.findAllByOrderByRatingDesc();
        }
        return clinics.stream().map(this::toDto).toList();
    }

    public ClinicDto getClinic(Long id) {
        Clinic c = clinicRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Клиника не найдена."));
        return toDto(c);
    }

    public ClinicDto toDto(Clinic c) {
        return new ClinicDto(
            c.getId(),
            c.getName(),
            c.getCity(),
            c.getType(),
            c.getAddress(),
            c.getRating(),
            c.getWorkingHours(),
            c.getPhone(),
            c.getDescription(),
            c.isLabAvailable()
        );
    }
}
