package com.matibabu.backend.application.encounter;

import com.matibabu.backend.config.NodeIdentity;
import com.matibabu.backend.domain.department.Department;
import com.matibabu.backend.domain.department.DepartmentRepository;
import com.matibabu.backend.domain.encounter.Encounter;
import com.matibabu.backend.domain.encounter.EncounterRepository;
import com.matibabu.backend.domain.encounter.EncounterStatus;
import com.matibabu.backend.exception.DepartmentFacilityMismatchException;
import com.matibabu.backend.exception.DepartmentNotActiveException;
import com.matibabu.backend.exception.DepartmentNotFoundException;
import com.matibabu.backend.exception.EncounterNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EncounterServiceTest {

    private static final Instant STARTED_AT = Instant.parse("2026-08-20T10:00:00Z");
    private static final Instant ENDED_AT = Instant.parse("2026-08-20T11:00:00Z");

    private final UUID patientId = UUID.randomUUID();
    private final UUID clinicianId = UUID.randomUUID();
    private final UUID facilityId = UUID.randomUUID();
    private final UUID departmentId = UUID.randomUUID();

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private NodeIdentity nodeIdentity;

    private InMemoryEncounterRepository encounterRepository;
    private EncounterService service;

    @BeforeEach
    void setUp() {
        encounterRepository = new InMemoryEncounterRepository();
        service = new EncounterService(encounterRepository, departmentRepository, nodeIdentity);
    }

    // Start

    @Test
    void startSavesActiveEncounter() {
        givenDepartment(facilityId, true);

        Encounter encounter = start();

        assertNotNull(encounter.getId());
        assertEquals(patientId, encounter.getPatientId());
        assertEquals(clinicianId, encounter.getAttendingClinicianId());
        assertEquals(facilityId, encounter.getFacilityId());
        assertEquals(departmentId, encounter.getDepartmentId());
        assertEquals(STARTED_AT, encounter.getStartedAt());
        assertEquals(EncounterStatus.ACTIVE, encounter.getStatus());
        assertNull(encounter.getEndedAt());
        assertSame(encounter, encounterRepository.findById(encounter.getId()).orElseThrow());
        verify(departmentRepository).findById(departmentId);
    }

    @Test
    void startRejectsMissingDepartment() {
        when(nodeIdentity.facilityId()).thenReturn(facilityId);
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.empty());

        DepartmentNotFoundException exception =
                assertThrows(DepartmentNotFoundException.class, this::start);

        assertTrue(exception.getMessage().contains(departmentId.toString()));
        assertTrue(encounterRepository.isEmpty());
    }

    @Test
    void startRejectsDepartmentFromAnotherFacility() {
        givenDepartment(UUID.randomUUID(), true);

        DepartmentFacilityMismatchException exception =
                assertThrows(DepartmentFacilityMismatchException.class, this::start);

        assertTrue(exception.getMessage().contains(departmentId.toString()));
        assertTrue(exception.getMessage().contains(facilityId.toString()));
        assertTrue(encounterRepository.isEmpty());
    }

    @Test
    void startRejectsInactiveDepartment() {
        givenDepartment(facilityId, false);

        DepartmentNotActiveException exception =
                assertThrows(DepartmentNotActiveException.class, this::start);

        assertTrue(exception.getMessage().contains(departmentId.toString()));
        assertTrue(encounterRepository.isEmpty());
    }

    // Get

    @Test
    void getByIdReturnsEncounterWhenFound() {
        Encounter encounter = savedEncounter();

        Encounter result = service.getById(encounter.getId());

        assertNotNull(result);
        assertEquals(encounter.getId(), result.getId());
        assertEquals(patientId, result.getPatientId());
        assertEquals(EncounterStatus.ACTIVE, result.getStatus());
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        assertThrows(EncounterNotFoundException.class,
                () -> service.getById(UUID.randomUUID()));
    }

    // Discharge

    @Test
    void dischargeUpdatesEncounter() {
        Encounter encounter = savedEncounter();

        service.discharge(encounter.getId(), ENDED_AT);

        assertEnded(encounter.getId(), EncounterStatus.DISCHARGED);
    }

    @Test
    void dischargeThrowsWhenNotFound() {
        assertThrows(EncounterNotFoundException.class,
                () -> service.discharge(UUID.randomUUID(), ENDED_AT));
    }

    // Cancel

    @Test
    void cancelUpdatesEncounter() {
        Encounter encounter = savedEncounter();

        service.cancel(encounter.getId(), ENDED_AT);

        assertEnded(encounter.getId(), EncounterStatus.CANCELLED);
    }

    @Test
    void cancelThrowsWhenNotFound() {
        assertThrows(EncounterNotFoundException.class,
                () -> service.cancel(UUID.randomUUID(), ENDED_AT));
    }

    // Helpers

    private void givenDepartment(UUID departmentFacilityId, boolean active) {
        Department department = Department.reconstitute(
                departmentId, departmentFacilityId, "OPD", "Outpatient Department", active);

        when(nodeIdentity.facilityId()).thenReturn(facilityId);
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
    }

    private Encounter start() {
        return service.start(patientId, clinicianId, departmentId, STARTED_AT);
    }

    private Encounter savedEncounter() {
        return encounterRepository.save(Encounter.start(
                patientId, clinicianId, facilityId, departmentId, STARTED_AT));
    }

    private void assertEnded(UUID encounterId, EncounterStatus expectedStatus) {
        Encounter saved = encounterRepository.findById(encounterId).orElseThrow();
        assertEquals(expectedStatus, saved.getStatus());
        assertEquals(ENDED_AT, saved.getEndedAt());
    }

    private static class InMemoryEncounterRepository implements EncounterRepository {

        private final Map<UUID, Encounter> encounters = new HashMap<>();

        @Override
        public Encounter save(Encounter encounter) {
            encounters.put(encounter.getId(), encounter);
            return encounter;
        }

        @Override
        public Optional<Encounter> findById(UUID id) {
            return Optional.ofNullable(encounters.get(id));
        }

        boolean isEmpty() {
            return encounters.isEmpty();
        }
    }
}