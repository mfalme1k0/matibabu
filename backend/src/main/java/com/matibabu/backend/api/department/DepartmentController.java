package com.matibabu.backend.api.department;

import com.matibabu.backend.application.department.CreateDepartmentService;
import com.matibabu.backend.application.department.DeactivateDepartmentService;
import com.matibabu.backend.application.department.ListDepartmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/departments")
public class DepartmentController {

    private final CreateDepartmentService createDepartmentService;
    private final ListDepartmentService listDepartmentService;
    private final DeactivateDepartmentService deactivateDepartmentService;

    public DepartmentController(
            CreateDepartmentService createDepartmentService,
            ListDepartmentService listDepartmentService,
            DeactivateDepartmentService deactivateDepartmentService
    ) {
        this.createDepartmentService = createDepartmentService;
        this.listDepartmentService = listDepartmentService;
        this.deactivateDepartmentService = deactivateDepartmentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentResponse create(@Valid @RequestBody CreateDepartmentRequest request) {
        return DepartmentResponse.from(
                createDepartmentService.create(
                        request.facilityId(),
                        request.code(),
                        request.name()
                )
        );
    }

    @GetMapping("/{id}")
    public DepartmentResponse getById(@PathVariable UUID id) {
        return DepartmentResponse.from(listDepartmentService.getById(id));
    }

    @GetMapping
    public List<DepartmentResponse> listByFacility(
            @RequestParam UUID facilityId,
            @RequestParam(defaultValue = "false") boolean activeOnly
    ) {
        List<com.matibabu.backend.domain.department.Department> departments = activeOnly
                ? listDepartmentService.findAllActive(facilityId)
                : listDepartmentService.findByFacilityId(facilityId);

        return departments.stream()
                .map(DepartmentResponse::from)
                .toList();
    }

    @PostMapping("/{id}/deactivate")
    public DepartmentResponse deactivate(@PathVariable UUID id) {
        return DepartmentResponse.from(deactivateDepartmentService.deactivate(id));
    }
}
