package com.matibabu.backend.application.referral;

import com.matibabu.backend.domain.encounter.Encounter;
import com.matibabu.backend.domain.encounter.EncounterRepository;
import com.matibabu.backend.domain.facility.Facility;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.domain.medicalrecord.Diagnosis;
import com.matibabu.backend.domain.medicalrecord.MedicalRecord;
import com.matibabu.backend.domain.medicalrecord.MedicalRecordRepository;
import com.matibabu.backend.domain.referral.Referral;
import com.matibabu.backend.domain.referral.ReferralRepository;
import com.matibabu.backend.domain.referral.ReferralUrgency;
import com.matibabu.backend.exception.EncounterNotFoundException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import com.matibabu.backend.exception.InvalidDiagnosisReferenceException;
import com.matibabu.backend.exception.ReferralNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class ReferralServiceTest {

    private final UUID referralId = UUID.randomUUID();
    private final UUID encounterId = UUID.randomUUID();
    private final UUID patientId = UUID.randomUUID();
    private final UUID clinicianId = UUID.randomUUID();
    private final UUID facilityId = UUID.randomUUID();
    private final UUID diagnosisId = UUID.randomUUID();

    @Mock
    private ReferralRepository referralRepository;

    @Mock
    private EncounterRepository encounterRepository;

    @Mock
    private MedicalRecordRepository medicalRecordRepository;

    @Mock
    private FacilityRepository facilityRepository;

    @Mock
    private Referral referral;

    @InjectMocks
    private ReferralService service;

    // Create

    @Test
    void createWithoutDiagnosisSavesReferral() {
        givenEncounterAndFacilityExist();
        givenSaveReturnsArgument();

        Referral result = create(null);

        assertEquals(encounterId, result.getEncounterId());
        assertEquals(patientId, result.getPatientId());
        verify(referralRepository).save(result);
        verifyNoInteractions(medicalRecordRepository);
    }

    @Test
    void createWithDiagnosisFromEncounterSavesReferral() {
        givenEncounterAndFacilityExist();
        givenRecordWithDiagnosis(diagnosisId);
        givenSaveReturnsArgument();

        Referral result = create(diagnosisId);

        verify(referralRepository).save(result);
    }

    @Test
    void createThrowsWhenEncounterNotFound() {
        when(encounterRepository.findById(encounterId)).thenReturn(Optional.empty());

        assertThrows(EncounterNotFoundException.class, () -> create(null));
        verify(referralRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenReceivingFacilityNotFound() {
        givenEncounterExists();
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.empty());

        assertThrows(FacilityNotFoundException.class, () -> create(null));
        verify(referralRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenEncounterHasNoMedicalRecord() {
        givenEncounterAndFacilityExist();
        when(medicalRecordRepository.findByEncounterId(encounterId)).thenReturn(Optional.empty());

        assertThrows(InvalidDiagnosisReferenceException.class, () -> create(diagnosisId));
        verify(referralRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenDiagnosisBelongsElsewhere() {
        givenEncounterAndFacilityExist();
        givenRecordWithDiagnosis(UUID.randomUUID());

        assertThrows(InvalidDiagnosisReferenceException.class, () -> create(diagnosisId));
        verify(referralRepository, never()).save(any());
    }

    // Read

    @Test
    void getByIdReturnsReferral() {
        when(referralRepository.findById(referralId)).thenReturn(Optional.of(referral));

        assertSame(referral, service.getById(referralId));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(referralRepository.findById(referralId)).thenReturn(Optional.empty());

        assertThrows(ReferralNotFoundException.class, () -> service.getById(referralId));
    }

    @Test
    void listByEncounterReturnsReferrals() {
        when(referralRepository.findByEncounterId(encounterId)).thenReturn(List.of(referral));

        assertEquals(List.of(referral), service.listByEncounter(encounterId));
    }

    @Test
    void listByPatientReturnsReferrals() {
        when(referralRepository.findByPatientId(patientId)).thenReturn(List.of(referral));

        assertEquals(List.of(referral), service.listByPatient(patientId));
    }

    // Resolve

    @Test
    void completeResolvesAndSavesReferral() {
        givenReferralCanBeSaved();

        assertSame(referral, service.complete(referralId, clinicianId));

        verify(referral).complete(eq(clinicianId), any(Instant.class));
        verify(referralRepository).save(referral);
    }

    @Test
    void completeThrowsWhenNotFound() {
        when(referralRepository.findById(referralId)).thenReturn(Optional.empty());

        assertThrows(ReferralNotFoundException.class,
                () -> service.complete(referralId, clinicianId));
        verify(referralRepository, never()).save(any());
    }

    @Test
    void cancelResolvesAndSavesReferral() {
        givenReferralCanBeSaved();

        assertSame(referral, service.cancel(referralId, clinicianId));

        verify(referral).cancel(eq(clinicianId), any(Instant.class));
        verify(referralRepository).save(referral);
    }

    @Test
    void cancelThrowsWhenNotFound() {
        when(referralRepository.findById(referralId)).thenReturn(Optional.empty());

        assertThrows(ReferralNotFoundException.class,
                () -> service.cancel(referralId, clinicianId));
        verify(referralRepository, never()).save(any());
    }

    // Helpers

    private Referral create(UUID diagnosis) {
        return service.create(
                encounterId, clinicianId, diagnosis, "Specialist review",
                ReferralUrgency.values()[0], facilityId, "Cardiology");
    }

    private void givenEncounterExists() {
        Encounter encounter = Encounter.start(
                patientId, clinicianId, UUID.randomUUID(), UUID.randomUUID(), Instant.now());
        when(encounterRepository.findById(encounterId)).thenReturn(Optional.of(encounter));
    }

    private void givenEncounterAndFacilityExist() {
        givenEncounterExists();
        when(facilityRepository.findById(facilityId))
                .thenReturn(Optional.of(mock(Facility.class)));
    }

    private void givenRecordWithDiagnosis(UUID id) {
        Diagnosis diagnosis = mock(Diagnosis.class);
        when(diagnosis.getId()).thenReturn(id);

        MedicalRecord record = mock(MedicalRecord.class);
        when(record.getDiagnoses()).thenReturn(List.of(diagnosis));

        when(medicalRecordRepository.findByEncounterId(encounterId))
                .thenReturn(Optional.of(record));
    }

    private void givenSaveReturnsArgument() {
        when(referralRepository.save(any(Referral.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    private void givenReferralCanBeSaved() {
        when(referralRepository.findById(referralId)).thenReturn(Optional.of(referral));
        when(referralRepository.save(referral)).thenReturn(referral);
    }
}