package com.matibabu.backend.application.referral;

import com.matibabu.backend.domain.referral.Referral;
import com.matibabu.backend.domain.referral.ReferralRepository;
import com.matibabu.backend.exception.ReferralNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GetReferralService {

    private final ReferralRepository referralRepository;

    public GetReferralService(ReferralRepository referralRepository) {
        this.referralRepository = referralRepository;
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
}
