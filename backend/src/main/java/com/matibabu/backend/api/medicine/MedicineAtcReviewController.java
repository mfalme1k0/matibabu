package com.matibabu.backend.api.medicine;

import com.matibabu.backend.application.medicine.MedicineService;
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

    private final MedicineService medicineService;

    public MedicineAtcReviewController(MedicineService medicineService) {
        this.medicineService = medicineService;
    }

    @GetMapping("/needs-review")
    public List<MedicineResponse> needsReview() {
        return medicineService.listUnresolvedAtcMappings().stream()
                .map(MedicineResponse::from)
                .toList();
    }

    @PatchMapping("/{id}/atc-mapping")
    public ResponseEntity<MedicineResponse> resolve(
            @PathVariable UUID id,
            @RequestBody ResolveAtcMappingRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        UUID reviewerId = principal.getId();

        return switch (request.action()) {
            case CONFIRM -> {
                if (request.atcCode() == null || request.atcCode().isBlank()) {
                    yield ResponseEntity.badRequest().build();
                }
                yield ResponseEntity.ok(MedicineResponse.from(
                        medicineService.confirm(id, request.atcCode(), reviewerId)));
            }
            case MARK_UNMAPPED -> ResponseEntity.ok(MedicineResponse.from(
                    medicineService.markUnmapped(id, reviewerId)));
        };
    }
}