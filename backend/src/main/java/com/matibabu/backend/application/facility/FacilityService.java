package com.matibabu.backend.application.facility;

import com.matibabu.backend.domain.facility.Facility;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.domain.facility.FacilityType;
import com.matibabu.backend.exception.DuplicateMflCodeException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FacilityService {

    private final FacilityRepository facilityRepository;

    public FacilityService(FacilityRepository facilityRepository) {
        this.facilityRepository = facilityRepository;
    }

    public Facility create(String name, FacilityType type, String mflCode) {
        if (mflCode != null && facilityRepository.existsByMflCode(mflCode)) {
            throw new DuplicateMflCodeException(mflCode);
        }

        Facility facility = Facility.create(name, type, mflCode);
        return facilityRepository.save(facility);
    }

    public Facility getById(UUID id) {
        return facilityRepository.findById(id)
                .orElseThrow(() -> new FacilityNotFoundException(id));
    }

    public List<Facility> listActive() {
        return facilityRepository.findAllActive();
    }

    public List<Facility> search(String query) {
        return facilityRepository.search(query);
    }

    @Transactional
    public Facility deactivate(UUID id) {
        Facility facility = getById(id);
        facility.deactivate();
        return facilityRepository.save(facility);
    }
}