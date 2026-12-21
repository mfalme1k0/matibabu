package com.matibabu.backend.api.facility;

import com.matibabu.backend.application.facility.FacilityService;
import com.matibabu.backend.domain.facility.Facility;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    private final FacilityService facilityService;

    public FacilityController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityResponse create(@RequestBody CreateFacilityRequest request) {
        return FacilityResponse.from(
                facilityService.create(request.name(), request.type(), request.mflCode())
        );
    }

    @GetMapping("/{id}")
    public FacilityResponse getById(@PathVariable UUID id) {
        return FacilityResponse.from(facilityService.getById(id));
    }

    @GetMapping
    public List<FacilityResponse> list(@RequestParam(required = false) String query) {
        List<Facility> facilities =
                (query == null || query.isBlank())
                        ? facilityService.listActive()
                        : facilityService.search(query);

        return facilities.stream()
                .map(FacilityResponse::from)
                .toList();
    }

    @PostMapping("/{id}/deactivate")
    public FacilityResponse deactivate(@PathVariable UUID id) {
        return FacilityResponse.from(facilityService.deactivate(id));
    }
}