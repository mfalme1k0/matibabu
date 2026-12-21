package com.matibabu.backend.application.referral;

import com.matibabu.backend.domain.encounter.Encounter;
import com.matibabu.backend.domain.encounter.EncounterRepository;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.domain.medicalrecord.MedicalRecord;
import com.matibabu.backend.domain.medicalrecord.MedicalRecordRepository;
import com.matibabu.backend.domain.referral.Referral;
import com.matibabu.backend.domain.referral.ReferralRepository;
import com.matibabu.backend.domain.referral.ReferralUrgency;
import com.matibabu.backend.exception.EncounterNotFoundException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import com.matibabu.backend.exception.InvalidDiagnosisReferenceException;
import com.matibabu.backend.exception.ReferralNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ReferralService {

    private final ReferralRepository referralRepository;
    private final EncounterRepository encounterRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final FacilityRepository facilityRepository;

    public ReferralService(
            ReferralRepository referralRepository,
            EncounterRepository encounterRepository,
            MedicalRecordRepository medicalRecordRepository,
            FacilityRepository facilityRepository
    ) {
        this.referralRepository = referralRepository;
        this.encounterRepository = encounterRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.facilityRepository = facilityRepository;
    }

    public Referral create(
            UUID encounterId,
            UUID referringClinicianId,
            UUID diagnosisId,
            String reason,
            ReferralUrgency urgency,
            UUID receivingFacilityId,
            String department
    ) {
        Encounter encounter = encounterRepository.findById(encounterId)
                .orElseThrow(() -> new EncounterNotFoundException(encounterId));

        facilityRepository.findById(receivingFacilityId)
                .orElseThrow(() -> new FacilityNotFoundException(receivingFacilityId));

        if (diagnosisId != null) {
            ensureDiagnosisBelongsToEncounter(diagnosisId, encounterId);
        }

        Referral referral = Referral.create(
                encounterId,
                encounter.getPatientId(),
                referringClinicianId,
                diagnosisId,
                reason,
                urgency,
                receivingFacilityId,
                department,
                Instant.now()
        );

        return referralRepository.save(referral);
    }

    public Referral getById(UUID id) {
        return referralRepository.findById(id)
                .orElseThrow(() -> new ReferralNotFoundException(id));
    }

    public List<Referral> listByEncounter(UUID encounterId) {
        return referralRepository.findByEncounterId(encounterId);
    }

    public List<Referral> listByPatient(UUID patientId) {
        return referralRepository.findByPatientId(patientId);
    }

    @Transactional
    public Referral complete(UUID referralId, UUID resolvedBy) {
        Referral referral = getById(referralId);
        referral.complete(resolvedBy, Instant.now());
        return referralRepository.save(referral);
    }

    @Transactional
    public Referral cancel(UUID referralId, UUID resolvedBy) {
        Referral referral = getById(referralId);
        referral.cancel(resolvedBy, Instant.now());
        return referralRepository.save(referral);
    }

    private void ensureDiagnosisBelongsToEncounter(UUID diagnosisId, UUID encounterId) {
        MedicalRecord medicalRecord = medicalRecordRepository.findByEncounterId(encounterId)
                .orElseThrow(() -> new InvalidDiagnosisReferenceException(diagnosisId, encounterId));

        boolean belongs = medicalRecord.getDiagnoses().stream()
                .anyMatch(diagnosis -> diagnosis.getId().equals(diagnosisId));

        if (!belongs) {
            throw new InvalidDiagnosisReferenceException(diagnosisId, encounterId);
        }
    }
}