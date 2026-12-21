package com.matibabu.backend.api.department;

import com.matibabu.backend.application.department.DepartmentService;
import com.matibabu.backend.domain.department.Department;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody CreateDepartmentRequest request) {
        return DepartmentResponse.from(
                departmentService.create(
                        request.facilityId(),
                        request.code(),
                        request.name()
                )
        );
    }

    @GetMapping("/{id}")
    public DepartmentResponse getById(@PathVariable UUID id) {
        return DepartmentResponse.from(departmentService.getById(id));
    }

    @GetMapping
    public List<DepartmentResponse> listByFacility(
            @RequestParam UUID facilityId,
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        List<Department> departments = activeOnly
                ? departmentService.findAllActive(facilityId)
                : departmentService.findByFacilityId(facilityId);

        return departments.stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @PostMapping("/{id}/deactivate")
    public DepartmentResponse deactivate(@PathVariable UUID id) {
        return DepartmentResponse.from(departmentService.deactivate(id));
    }
}