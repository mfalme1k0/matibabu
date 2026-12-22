package com.matibabu.backend.application.medicalrecord;

import com.matibabu.backend.domain.encounter.Encounter;
import com.matibabu.backend.domain.encounter.EncounterRepository;
import com.matibabu.backend.domain.medicalrecord.Allergy;
import com.matibabu.backend.domain.medicalrecord.ClinicalObservation;
import com.matibabu.backend.domain.medicalrecord.Diagnosis;
import com.matibabu.backend.domain.medicalrecord.DiagnosisType;
import com.matibabu.backend.domain.medicalrecord.MedicalRecord;
import com.matibabu.backend.domain.medicalrecord.MedicalRecordRepository;
import com.matibabu.backend.domain.medicalrecord.Treatment;
import com.matibabu.backend.domain.medicalrecord.Vital;
import com.matibabu.backend.domain.medicalrecord.VitalType;
import com.matibabu.backend.exception.EncounterNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final EncounterRepository encounterRepository;

    public MedicalRecordService(
            MedicalRecordRepository medicalRecordRepository,
            EncounterRepository encounterRepository
    ) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.encounterRepository = encounterRepository;
    }

    public MedicalRecord create(UUID encounterId) {
        // A medical record cannot exist for an encounter that does not exist.
        Encounter encounter = encounterRepository.findById(encounterId)
                .orElseThrow(() -> new EncounterNotFoundException(encounterId));

        // The patient ID comes from the encounter.
        MedicalRecord medicalRecord =
                new MedicalRecord(encounter.getPatientId(), encounterId);

        return medicalRecordRepository.save(medicalRecord);
    }

    public Optional<MedicalRecord> getByEncounterId(UUID encounterId) {
        return medicalRecordRepository.findByEncounterId(encounterId);
    }

    public List<MedicalRecord> list(UUID patientId) {
        return medicalRecordRepository.findByPatientId(patientId);
    }

    public MedicalRecord addAllergy(
            UUID medicalRecordId,
            String allergen,
            String reaction
    ) {
        MedicalRecord medicalRecord = findRecordOrThrow(medicalRecordId);
        medicalRecord.addAllergy(new Allergy(medicalRecordId, allergen, reaction));
        return medicalRecordRepository.save(medicalRecord);
    }

    public MedicalRecord addClinicalObservation(
            UUID medicalRecordId,
            String description
    ) {
        MedicalRecord medicalRecord = findRecordOrThrow(medicalRecordId);
        medicalRecord.addObservation(new ClinicalObservation(medicalRecordId, description));
        return medicalRecordRepository.save(medicalRecord);
    }

    public MedicalRecord addDiagnosis(
            UUID medicalRecordId,
            String description,
            DiagnosisType type
    ) {
        MedicalRecord medicalRecord = findRecordOrThrow(medicalRecordId);
        medicalRecord.addDiagnosis(new Diagnosis(medicalRecordId, description, type));
        return medicalRecordRepository.save(medicalRecord);
    }

    public MedicalRecord addTreatment(
            UUID medicalRecordId,
            UUID medicineId,
            UUID prescribedByClinicianId,
            String dose,
            String doseUnit,
            String route,
            String frequency,
            Integer durationDays,
            String notes
    ) {
        MedicalRecord medicalRecord = findRecordOrThrow(medicalRecordId);

        Treatment treatment = new Treatment(
                medicalRecordId,
                medicineId,
                prescribedByClinicianId,
                dose,
                doseUnit,
                route,
                frequency,
                durationDays,
                notes
        );

        medicalRecord.addTreatment(treatment);
        return medicalRecordRepository.save(medicalRecord);
    }

    public MedicalRecord addVital(
            UUID medicalRecordId,
            VitalType type,
            String value,
            String unit
    ) {
        MedicalRecord medicalRecord = findRecordOrThrow(medicalRecordId);
        medicalRecord.addVital(new Vital(medicalRecordId, type, value, unit));
        return medicalRecordRepository.save(medicalRecord);
    }

    private MedicalRecord findRecordOrThrow(UUID medicalRecordId) {
        return medicalRecordRepository.findById(medicalRecordId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Medical record not found: " + medicalRecordId
                ));
    }
}