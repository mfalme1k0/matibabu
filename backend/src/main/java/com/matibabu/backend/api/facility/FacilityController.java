package com.matibabu.backend.api.facility;

import com.matibabu.backend.application.facility.CreateFacilityService;
import com.matibabu.backend.application.facility.DeactivateFacilityService;
import com.matibabu.backend.application.facility.ListFacilitiesService;
import com.matibabu.backend.domain.facility.Facility;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    private final CreateFacilityService createFacilityService;
    private final ListFacilitiesService listFacilitiesService;
    private final DeactivateFacilityService deactivateFacilityService;

    public FacilityController(
            CreateFacilityService createFacilityService,
            ListFacilitiesService listFacilitiesService,
            DeactivateFacilityService deactivateFacilityService
    ) {
        this.createFacilityService = createFacilityService;
        this.listFacilitiesService = listFacilitiesService;
        this.deactivateFacilityService = deactivateFacilityService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FacilityResponse create(@RequestBody CreateFacilityRequest request) {
        return FacilityResponse.from(
                createFacilityService.create(request.name(), request.type(), request.mflCode())
        );
    }

    @GetMapping("/{id}")
    public FacilityResponse getById(@PathVariable UUID id) {
        return FacilityResponse.from(listFacilitiesService.getById(id));
    }

    @GetMapping
    public List<FacilityResponse> list(@RequestParam(required = false) String query) {
        List<Facility> facilities =
                (query == null || query.isBlank())
                        ? listFacilitiesService.listActive()
                        : listFacilitiesService.search(query);

        return facilities.stream()
                .map(FacilityResponse::from)
                .toList();
    }

    @PostMapping("/{id}/deactivate")
    public FacilityResponse deactivate(@PathVariable UUID id) {
        return FacilityResponse.from(deactivateFacilityService.deactivate(id));
    }
}
