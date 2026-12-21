package com.matibabu.backend.api.medicalrecord;

import com.matibabu.backend.application.medicalrecord.MedicalRecordService;
import com.matibabu.backend.domain.medicalrecord.DiagnosisType;
import com.matibabu.backend.domain.medicalrecord.MedicalRecord;
import com.matibabu.backend.domain.medicalrecord.VitalType;
import com.matibabu.backend.exception.MedicalRecordNotFoundException;
import com.matibabu.backend.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/encounters/{encounterId}/medical-record")
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;

    public MedicalRecordController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    // Creates a medical record for an existing encounter.
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MedicalRecordResponse create(@PathVariable UUID encounterId) {
        return MedicalRecordResponse.from(medicalRecordService.create(encounterId));
    }

    // Retrieves the medical record belonging to an encounter.
    @GetMapping
    public MedicalRecordResponse get(@PathVariable UUID encounterId) {
        return MedicalRecordResponse.from(findRecord(encounterId));
    }

    @PostMapping("/vitals")
    public ResponseEntity<MedicalRecordResponse> addVital(
            @PathVariable UUID encounterId,
            @RequestParam VitalType type,
            @RequestParam String value,
            @RequestParam String unit
    ) {
        UUID recordId = findRecord(encounterId).getId();
        return ok(medicalRecordService.addVital(recordId, type, value, unit));
    }

    @PostMapping("/observations")
    public ResponseEntity<MedicalRecordResponse> addObservation(
            @PathVariable UUID encounterId,
            @RequestParam String description
    ) {
        UUID recordId = findRecord(encounterId).getId();
        return ok(medicalRecordService.addClinicalObservation(recordId, description));
    }

    @PostMapping("/diagnoses")
    public ResponseEntity<MedicalRecordResponse> addDiagnosis(
            @PathVariable UUID encounterId,
            @RequestParam String description,
            @RequestParam DiagnosisType type
    ) {
        UUID recordId = findRecord(encounterId).getId();
        return ok(medicalRecordService.addDiagnosis(recordId, description, type));
    }

    /*
     * The prescribing clinician is taken from the authenticated
     * session, not from the request body: who performed the
     * treatment must not be something the client can spoof.
     */
    @PostMapping("/treatments")
    public ResponseEntity<MedicalRecordResponse> addTreatment(
            @PathVariable UUID encounterId,
            @RequestBody AddTreatmentRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        UUID recordId = findRecord(encounterId).getId();

        return ok(medicalRecordService.addTreatment(
                recordId,
                request.medicineId(),
                principal.getId(),
                request.dose(),
                request.doseUnit(),
                request.route(),
                request.frequency(),
                request.durationDays(),
                request.notes()
        ));
    }

    @PostMapping("/allergies")
    public ResponseEntity<MedicalRecordResponse> addAllergy(
            @PathVariable UUID encounterId,
            @RequestParam String allergen,
            @RequestParam String reaction
    ) {
        UUID recordId = findRecord(encounterId).getId();
        return ok(medicalRecordService.addAllergy(recordId, allergen, reaction));
    }

    private MedicalRecord findRecord(UUID encounterId) {
        return medicalRecordService.getByEncounterId(encounterId)
                .orElseThrow(() -> new MedicalRecordNotFoundException(encounterId));
    }

    private ResponseEntity<MedicalRecordResponse> ok(MedicalRecord medicalRecord) {
        return ResponseEntity.ok(MedicalRecordResponse.from(medicalRecord));
    }
}