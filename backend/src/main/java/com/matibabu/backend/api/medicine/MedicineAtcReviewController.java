package com.matibabu.backend.api.medicine;

import com.matibabu.backend.application.medicine.ListUnresolvedAtcMappingsService;
import com.matibabu.backend.application.medicine.ResolveAtcMappingService;
import com.matibabu.backend.security.CustomUserDetails;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;


@RestController
@RequestMapping("/api/admin/medicines")
public class MedicineAtcReviewController {

    private final ListUnresolvedAtcMappingsService listUnresolvedAtcMappingsService;
    private final ResolveAtcMappingService resolveAtcMappingService;

    public MedicineAtcReviewController(
            ListUnresolvedAtcMappingsService listUnresolvedAtcMappingsService,
            ResolveAtcMappingService resolveAtcMappingService
    ) {
        this.listUnresolvedAtcMappingsService = listUnresolvedAtcMappingsService;
        this.resolveAtcMappingService = resolveAtcMappingService;
    }

    @GetMapping("/needs-review")
    public List<MedicineResponse> needsReview() {
        return listUnresolvedAtcMappingsService.list().stream()
                .map(MedicineResponse::from)
                .toList();
    }

    @PatchMapping("/{id}/atc-mapping")
    public ResponseEntity<MedicineResponse> resolve(
            @PathVariable UUID id,
            @RequestBody ResolveAtcMappingRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        UUID reviewerId = principal.getClinician().getId();

        var medicine = switch (request.action()) {
            case CONFIRM -> {
                if (request.atcCode() == null || request.atcCode().isBlank()) {
                    yield null;
                }
                yield resolveAtcMappingService.confirm(id, request.atcCode(), reviewerId);
            }
            case MARK_UNMAPPED -> resolveAtcMappingService.markUnmapped(id, reviewerId);
        };

        if (medicine == null) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(MedicineResponse.from(medicine));
    }
}
