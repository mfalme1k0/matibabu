package com.matibabu.backend.application.department;

import com.matibabu.backend.domain.department.Department;
import com.matibabu.backend.domain.department.DepartmentRepository;
import com.matibabu.backend.domain.facility.Facility;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.exception.DepartmentCodeAlreadyExistsException;
import com.matibabu.backend.exception.DepartmentNotFoundException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    private final UUID facilityId = UUID.randomUUID();
    private final UUID departmentId = UUID.randomUUID();

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private FacilityRepository facilityRepository;

    @InjectMocks
    private DepartmentService service;

    // Create

    @Test
    void createSavesNewDepartment() {
        when(facilityRepository.existsById(facilityId)).thenReturn(true);
        when(departmentRepository.existsByFacilityIdAndCode(facilityId, "OPD")).thenReturn(false);
        when(departmentRepository.save(any(Department.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Department result = service.create(facilityId, "OPD", "Outpatient Department");

        assertEquals(facilityId, result.getFacilityId());
        assertTrue(result.isActive());
        verify(departmentRepository).save(result);
    }

    @Test
    void createThrowsWhenFacilityNotFound() {
        when(facilityRepository.existsById(facilityId)).thenReturn(false);

        assertThrows(FacilityNotFoundException.class,
                () -> service.create(facilityId, "OPD", "Outpatient Department"));
        verify(departmentRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenCodeAlreadyExists() {
        when(facilityRepository.existsById(facilityId)).thenReturn(true);
        when(departmentRepository.existsByFacilityIdAndCode(facilityId, "OPD")).thenReturn(true);

        assertThrows(DepartmentCodeAlreadyExistsException.class,
                () -> service.create(facilityId, "OPD", "Outpatient Department"));
        verify(departmentRepository, never()).save(any());
    }

    // Read

    @Test
    void getByIdReturnsDepartment() {
        Department department = department();
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));

        assertSame(department, service.getById(departmentId));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.empty());

        assertThrows(DepartmentNotFoundException.class, () -> service.getById(departmentId));
    }

    @Test
    void findByFacilityIdReturnsDepartments() {
        List<Department> departments = List.of(department());
        givenFacilityExists();
        when(departmentRepository.findByFacilityId(facilityId)).thenReturn(departments);

        assertEquals(departments, service.findByFacilityId(facilityId));
    }

    @Test
    void findByFacilityIdThrowsWhenFacilityNotFound() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.empty());

        assertThrows(FacilityNotFoundException.class, () -> service.findByFacilityId(facilityId));
        verifyNoInteractions(departmentRepository);
    }

    @Test
    void findAllActiveReturnsDepartments() {
        List<Department> departments = List.of(department());
        givenFacilityExists();
        when(departmentRepository.findAllActive(facilityId)).thenReturn(departments);

        assertEquals(departments, service.findAllActive(facilityId));
    }

    @Test
    void findAllActiveThrowsWhenFacilityNotFound() {
        when(facilityRepository.findById(facilityId)).thenReturn(Optional.empty());

        assertThrows(FacilityNotFoundException.class, () -> service.findAllActive(facilityId));
        verifyNoInteractions(departmentRepository);
    }

    // Deactivate

    @Test
    void deactivateMarksDepartmentInactiveAndSaves() {
        Department department = department();
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.of(department));
        when(departmentRepository.save(department)).thenReturn(department);

        Department result = service.deactivate(departmentId);

        assertFalse(result.isActive());
        verify(departmentRepository).save(department);
    }

    @Test
    void deactivateThrowsWhenNotFound() {
        when(departmentRepository.findById(departmentId)).thenReturn(Optional.empty());

        assertThrows(DepartmentNotFoundException.class, () -> service.deactivate(departmentId));
        verify(departmentRepository, never()).save(any());
    }

    // Helpers

    private Department department() {
        return Department.reconstitute(
                departmentId, facilityId, "OPD", "Outpatient Department", true);
    }

    private void givenFacilityExists() {
        when(facilityRepository.findById(facilityId))
                .thenReturn(Optional.of(mock(Facility.class)));
    }
}