package com.sana.health.controller;

import com.sana.health.dto.AuthDtos.UserDto;
import com.sana.health.dto.ClinicalDtos.*;
import com.sana.health.mapper.SanaMapper;
import com.sana.health.security.UserPrincipal;
import com.sana.health.service.EmrService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/emr")
@Tag(name = "EMR (Medical Record)", description = "Электронная медицинская карта, аллергии и результаты анализов")
public class EmrController {

    private final EmrService emrService;
    private final SanaMapper mapper;

    public EmrController(EmrService emrService, SanaMapper mapper) {
        this.emrService = emrService;
        this.mapper = mapper;
    }

    @GetMapping("/me")
    @Operation(summary = "Получить электронную медкарту текущего пациента")
    public MedicalRecordDto myRecord(@AuthenticationPrincipal UserPrincipal principal) {
        return emrService.getOrCreateRecord(principal.getId());
    }

    @PutMapping("/me")
    @Operation(summary = "Обновить данные собственной медкарты")
    public MedicalRecordDto updateMyRecord(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestBody UpdateMedicalRecordRequest request
    ) {
        return emrService.updateRecord(principal.getId(), request);
    }

    @PostMapping("/me/allergies")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить аллергию в свою медкарту")
    public AllergyDto addMyAllergy(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateAllergyRequest request
    ) {
        return emrService.addAllergy(principal.getId(), request);
    }

    @DeleteMapping("/me/allergies/{allergyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить аллергию из своей медкарты")
    public void deleteMyAllergy(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long allergyId
    ) {
        emrService.deleteAllergy(principal.getId(), allergyId);
    }

    @GetMapping("/patients")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Список пациентов клиники (для врачей и администраторов)")
    public List<UserDto> listPatients() {
        return emrService.listPatients().stream().map(u -> mapper.toUserDto(u, null)).toList();
    }

    @GetMapping("/patients/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Открыть электронную медкарту пациента (для врача)")
    public MedicalRecordDto getPatientRecord(@PathVariable Long patientId) {
        return emrService.getOrCreateRecord(patientId);
    }

    @PutMapping("/patients/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @Operation(summary = "Обновить клиническую информацию медкарты пациента")
    public MedicalRecordDto updatePatientRecord(
        @PathVariable Long patientId,
        @RequestBody UpdateMedicalRecordRequest request
    ) {
        return emrService.updateRecord(patientId, request);
    }

    @PostMapping("/patients/{patientId}/allergies")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить аллергию в карту пациента")
    public AllergyDto addPatientAllergy(
        @PathVariable Long patientId,
        @Valid @RequestBody CreateAllergyRequest request
    ) {
        return emrService.addAllergy(patientId, request);
    }

    @PostMapping("/patients/{patientId}/labs")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить результат лабораторного анализа пациенту")
    public LabResultDto addPatientLab(
        @PathVariable Long patientId,
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody CreateLabResultRequest request
    ) {
        return emrService.addLabResult(patientId, request, principal.getFullName());
    }
}
