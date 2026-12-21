package com.matibabu.backend.application.encounter;

import com.matibabu.backend.config.NodeIdentity;
import com.matibabu.backend.domain.department.Department;
import com.matibabu.backend.domain.department.DepartmentRepository;
import com.matibabu.backend.domain.encounter.Encounter;
import com.matibabu.backend.domain.encounter.EncounterRepository;
import com.matibabu.backend.exception.DepartmentFacilityMismatchException;
import com.matibabu.backend.exception.DepartmentNotActiveException;
import com.matibabu.backend.exception.DepartmentNotFoundException;
import com.matibabu.backend.exception.EncounterNotFoundException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
public class EncounterService {

    private final EncounterRepository encounterRepository;
    private final DepartmentRepository departmentRepository;
    private final NodeIdentity nodeIdentity;

    public EncounterService(
            EncounterRepository encounterRepository,
            DepartmentRepository departmentRepository,
            NodeIdentity nodeIdentity
    ) {
        this.encounterRepository = encounterRepository;
        this.departmentRepository = departmentRepository;
        this.nodeIdentity = nodeIdentity;
    }

    public Encounter start(
            UUID patientId,
            UUID attendingClinicianId,
            UUID departmentId,
            Instant now
    ) {
        UUID facilityId = nodeIdentity.facilityId();

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException(departmentId));

        if (!department.getFacilityId().equals(facilityId)) {
            throw new DepartmentFacilityMismatchException(departmentId, facilityId);
        }

        if (!department.isActive()) {
            throw new DepartmentNotActiveException(departmentId);
        }

        Encounter encounter = Encounter.start(
                patientId,
                attendingClinicianId,
                facilityId,
                departmentId,
                now
        );

        return encounterRepository.save(encounter);
    }

    public Encounter getById(UUID id) {
        return encounterRepository.findById(id)
                .orElseThrow(() -> new EncounterNotFoundException(id));
    }

    // The domain controls whether the encounter can be discharged.
    public void discharge(UUID encounterId, Instant now) {
        Encounter encounter = getById(encounterId);
        encounter.discharge(now);
        encounterRepository.save(encounter);
    }

    // The domain Encounter class handles the business logic of cancelling.
    public void cancel(UUID encounterId, Instant now) {
        Encounter encounter = getById(encounterId);
        encounter.cancel(now);
        encounterRepository.save(encounter);
    }
}