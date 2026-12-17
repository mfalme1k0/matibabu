package com.matibabu.backend.api.encounter;

import com.matibabu.backend.application.encounter.CancelEncounterService;
import com.matibabu.backend.application.encounter.DischargeEncounterService;
import com.matibabu.backend.application.encounter.GetEncounterService;
import com.matibabu.backend.application.encounter.StartEncounterService;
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

    private final StartEncounterService startEncounterService;
    private final GetEncounterService getEncounterService;
    private final DischargeEncounterService dischargeEncounterService;
    private final CancelEncounterService cancelEncounterService;

    public EncounterController(
            StartEncounterService startEncounterService,
            GetEncounterService getEncounterService,
            DischargeEncounterService dischargeEncounterService,
            CancelEncounterService cancelEncounterService
    ) {
        this.startEncounterService = startEncounterService;
        this.getEncounterService = getEncounterService;
        this.dischargeEncounterService = dischargeEncounterService;
        this.cancelEncounterService = cancelEncounterService;
    }

    @GetMapping("/{id}")
    public EncounterResponse getById(@PathVariable UUID id) {
        return EncounterResponse.from(
                getEncounterService.getById(id)
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EncounterResponse start(
            @Valid @RequestBody StartEncounterRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return EncounterResponse.from(
                startEncounterService.start(
                        request.patientId(),
                        principal.getClinician().getId(),
                        request.departmentId(),
                        Instant.now()
                )
        );
    }

    @PostMapping("/{id}/discharge")
    public EncounterResponse discharge(@PathVariable UUID id) {

        dischargeEncounterService.discharge(
                id,
                Instant.now()
        );

        return EncounterResponse.from(
                getEncounterService.getById(id)
        );
    }

    @PostMapping("/{id}/cancel")
    public EncounterResponse cancel(@PathVariable UUID id) {

        cancelEncounterService.cancel(
                id,
                Instant.now()
        );

        return EncounterResponse.from(
                getEncounterService.getById(id)
        );
    }
}

