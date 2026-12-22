package com.matibabu.backend.application.department;

import com.matibabu.backend.domain.department.Department;
import com.matibabu.backend.domain.department.DepartmentRepository;
import com.matibabu.backend.domain.facility.FacilityRepository;
import com.matibabu.backend.exception.DepartmentCodeAlreadyExistsException;
import com.matibabu.backend.exception.DepartmentNotFoundException;
import com.matibabu.backend.exception.FacilityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final FacilityRepository facilityRepository;

    public DepartmentService(
            DepartmentRepository departmentRepository,
            FacilityRepository facilityRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.facilityRepository = facilityRepository;
    }

    public Department create(UUID facilityId, String code, String name) {
        if (!facilityRepository.existsById(facilityId)) {
            throw new FacilityNotFoundException(facilityId);
        }
        if (departmentRepository.existsByFacilityIdAndCode(facilityId, code)) {
            throw new DepartmentCodeAlreadyExistsException(facilityId, code);
        }

        Department department = Department.create(facilityId, code, name);
        return departmentRepository.save(department);
    }

    public Department getById(UUID id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException(id));
    }

    public List<Department> findByFacilityId(UUID facilityId) {
        ensureFacilityExists(facilityId);
        return departmentRepository.findByFacilityId(facilityId);
    }

    public List<Department> findAllActive(UUID facilityId) {
        ensureFacilityExists(facilityId);
        return departmentRepository.findAllActive(facilityId);
    }

    @Transactional
    public Department deactivate(UUID id) {
        Department department = getById(id);
        department.deactivate();
        return departmentRepository.save(department);
    }

    private void ensureFacilityExists(UUID facilityId) {
        facilityRepository.findById(facilityId)
                .orElseThrow(() -> new FacilityNotFoundException(facilityId));
    }
}