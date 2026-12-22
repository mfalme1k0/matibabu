package com.matibabu.backend.api.encounter;

import com.matibabu.backend.application.encounter.EncounterService;
import com.matibabu.backend.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/encounters")
public class EncounterController {

    private final EncounterService encounterService;

    public EncounterController(EncounterService encounterService) {
        this.encounterService = encounterService;
    }

    @GetMapping("/{id}")
    public EncounterResponse getById(@PathVariable UUID id) {
        return findResponse(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EncounterResponse start(
            @Valid @RequestBody StartEncounterRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return EncounterResponse.from(
                encounterService.start(
                        request.patientId(),
                        principal.getId(),
                        request.departmentId(),
                        Instant.now()
                )
        );
    }

    @PostMapping("/{id}/discharge")
    public EncounterResponse discharge(@PathVariable UUID id) {
        encounterService.discharge(id, Instant.now());
        return findResponse(id);
    }

    @PostMapping("/{id}/cancel")
    public EncounterResponse cancel(@PathVariable UUID id) {
        encounterService.cancel(id, Instant.now());
        return findResponse(id);
    }

    private EncounterResponse findResponse(UUID id) {
        return EncounterResponse.from(encounterService.getById(id));
    }
}