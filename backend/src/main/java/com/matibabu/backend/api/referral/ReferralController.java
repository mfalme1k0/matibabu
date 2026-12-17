package com.matibabu.backend.api.referral;

import com.matibabu.backend.application.referral.CancelReferralService;
import com.matibabu.backend.application.referral.CompleteReferralService;
import com.matibabu.backend.application.referral.CreateReferralService;
import com.matibabu.backend.application.referral.GetReferralService;
import com.matibabu.backend.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ReferralController {

    private final CreateReferralService createReferralService;
    private final GetReferralService getReferralService;
    private final CompleteReferralService completeReferralService;
    private final CancelReferralService cancelReferralService;

    public ReferralController(
            CreateReferralService createReferralService,
            GetReferralService getReferralService,
            CompleteReferralService completeReferralService,
            CancelReferralService cancelReferralService
    ) {
        this.createReferralService = createReferralService;
        this.getReferralService = getReferralService;
        this.completeReferralService = completeReferralService;
        this.cancelReferralService = cancelReferralService;
    }


    @PostMapping("/api/encounters/{encounterId}/referrals")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferralResponse create(
            @PathVariable UUID encounterId,
            @RequestBody CreateReferralRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(
                createReferralService.create(
                        encounterId,
                        principal.getClinician().getId(),
                        request.diagnosisId(),
                        request.reason(),
                        request.urgency(),
                        request.receivingFacilityId(),
                        request.department()
                )
        );
    }

    @GetMapping("/api/referrals/{id}")
    public ReferralResponse getById(@PathVariable UUID id) {
        return ReferralResponse.from(getReferralService.getById(id));
    }

    @GetMapping("/api/encounters/{encounterId}/referrals")
    public List<ReferralResponse> listByEncounter(@PathVariable UUID encounterId) {
        return getReferralService.listByEncounter(encounterId).stream()
                .map(ReferralResponse::from)
                .toList();
    }

    @GetMapping("/api/patients/{patientId}/referrals")
    public List<ReferralResponse> listByPatient(@PathVariable UUID patientId) {
        return getReferralService.listByPatient(patientId).stream()
                .map(ReferralResponse::from)
                .toList();
    }


    @PostMapping("/api/referrals/{id}/complete")
    public ReferralResponse complete(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(
                completeReferralService.complete(id, principal.getClinician().getId())
        );
    }

    @PostMapping("/api/referrals/{id}/cancel")
    public ReferralResponse cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(
                cancelReferralService.cancel(id, principal.getClinician().getId())
        );
    }
}
