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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicalRecordServiceTest {

    private final UUID recordId = UUID.randomUUID();
    private final UUID encounterId = UUID.randomUUID();
    private final UUID patientId = UUID.randomUUID();

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private EncounterRepository encounterRepository;

    @Mock
    private MedicalRecord record;

    @InjectMocks
    private MedicalRecordService service;

    // Create

    @Test
    void createSavesRecordForEncounterPatient() {
        Encounter encounter = Encounter.start(
                patientId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                Instant.parse("2026-08-20T10:00:00Z"));
        when(encounterRepository.findById(encounterId)).thenReturn(Optional.of(encounter));
        when(medicalRecordRepository.save(any(MedicalRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MedicalRecord result = service.create(encounterId);

        assertEquals(patientId, result.getPatientId());
        assertEquals(encounterId, result.getEncounterId());
        verify(medicalRecordRepository).save(result);
    }

    @Test
    void createThrowsWhenEncounterNotFound() {
        when(encounterRepository.findById(encounterId)).thenReturn(Optional.empty());

        assertThrows(EncounterNotFoundException.class, () -> service.create(encounterId));
        verify(medicalRecordRepository, never()).save(any());
    }

    // Read

    @Test
    void getByEncounterIdReturnsRecord() {
        when(medicalRecordRepository.findByEncounterId(encounterId)).thenReturn(Optional.of(record));

        assertSame(record, service.getByEncounterId(encounterId).orElseThrow());
    }

    @Test
    void getByEncounterIdReturnsEmptyWhenNoRecord() {
        when(medicalRecordRepository.findByEncounterId(encounterId)).thenReturn(Optional.empty());

        assertTrue(service.getByEncounterId(encounterId).isEmpty());
    }

    @Test
    void listReturnsPatientRecords() {
        when(medicalRecordRepository.findByPatientId(patientId)).thenReturn(List.of(record));

        assertEquals(List.of(record), service.list(patientId));
    }

    @Test
    void listReturnsEmptyWhenPatientHasNoRecords() {
        when(medicalRecordRepository.findByPatientId(patientId)).thenReturn(List.of());

        assertTrue(service.list(patientId).isEmpty());
    }

    // Add: success

    @Test
    void addAllergyUpdatesAndSavesRecord() {
        givenRecordExists();

        assertSame(record, service.addAllergy(recordId, "Penicillin", "Rash"));

        verify(record).addAllergy(any(Allergy.class));
        verify(medicalRecordRepository).save(record);
    }

    @Test
    void addClinicalObservationUpdatesAndSavesRecord() {
        givenRecordExists();

        assertSame(record, service.addClinicalObservation(recordId, "Persistent cough"));

        verify(record).addObservation(any(ClinicalObservation.class));
        verify(medicalRecordRepository).save(record);
    }

    @Test
    void addDiagnosisUpdatesAndSavesRecord() {
        givenRecordExists();

        assertSame(record, service.addDiagnosis(recordId, "Malaria", DiagnosisType.values()[0]));

        verify(record).addDiagnosis(any(Diagnosis.class));
        verify(medicalRecordRepository).save(record);
    }

    @Test
    void addTreatmentUpdatesAndSavesRecord() {
        givenRecordExists();

        assertSame(record, addTreatment());

        verify(record).addTreatment(any(Treatment.class));
        verify(medicalRecordRepository).save(record);
    }

    @Test
    void addVitalUpdatesAndSavesRecord() {
        givenRecordExists();

        assertSame(record, service.addVital(recordId, VitalType.values()[0], "37.2", "C"));

        verify(record).addVital(any(Vital.class));
        verify(medicalRecordRepository).save(record);
    }

    // Add: record not found

    @Test
    void addAllergyThrowsWhenRecordNotFound() {
        assertRecordNotFound(() -> service.addAllergy(recordId, "Penicillin", "Rash"));
    }

    @Test
    void addClinicalObservationThrowsWhenRecordNotFound() {
        assertRecordNotFound(() -> service.addClinicalObservation(recordId, "Persistent cough"));
    }

    @Test
    void addDiagnosisThrowsWhenRecordNotFound() {
        assertRecordNotFound(
                () -> service.addDiagnosis(recordId, "Malaria", DiagnosisType.values()[0]));
    }

    @Test
    void addTreatmentThrowsWhenRecordNotFound() {
        assertRecordNotFound(this::addTreatment);
    }

    @Test
    void addVitalThrowsWhenRecordNotFound() {
        assertRecordNotFound(
                () -> service.addVital(recordId, VitalType.values()[0], "37.2", "C"));
    }

    // Helpers

    private void givenRecordExists() {
        when(medicalRecordRepository.findById(recordId)).thenReturn(Optional.of(record));
        when(medicalRecordRepository.save(record)).thenReturn(record);
    }

    private MedicalRecord addTreatment() {
        return service.addTreatment(
                recordId, UUID.randomUUID(), UUID.randomUUID(),
                "500", "mg", "oral", "twice daily", 5, "After meals");
    }

    private void assertRecordNotFound(Executable action) {
        when(medicalRecordRepository.findById(recordId)).thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, action);

        assertEquals("Medical record not found: " + recordId, exception.getMessage());
        verify(medicalRecordRepository, never()).save(any());
    }
}