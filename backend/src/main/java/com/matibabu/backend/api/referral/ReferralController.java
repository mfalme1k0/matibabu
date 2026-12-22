package com.matibabu.backend.api.referral;

import com.matibabu.backend.application.referral.ReferralService;
import com.matibabu.backend.domain.referral.Referral;
import com.matibabu.backend.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ReferralController {

    private final ReferralService referralService;

    public ReferralController(ReferralService referralService) {
        this.referralService = referralService;
    }

    @PostMapping("/api/encounters/{encounterId}/referrals")
    @ResponseStatus(HttpStatus.CREATED)
    public ReferralResponse create(
            @PathVariable UUID encounterId,
            @RequestBody CreateReferralRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(
                referralService.create(
                        encounterId,
                        principal.getId(),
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
        return ReferralResponse.from(referralService.getById(id));
    }

    @GetMapping("/api/encounters/{encounterId}/referrals")
    public List<ReferralResponse> listByEncounter(@PathVariable UUID encounterId) {
        return toResponses(referralService.listByEncounter(encounterId));
    }

    @GetMapping("/api/patients/{patientId}/referrals")
    public List<ReferralResponse> listByPatient(@PathVariable UUID patientId) {
        return toResponses(referralService.listByPatient(patientId));
    }

    @PostMapping("/api/referrals/{id}/complete")
    public ReferralResponse complete(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(referralService.complete(id, principal.getId()));
    }

    @PostMapping("/api/referrals/{id}/cancel")
    public ReferralResponse cancel(
            @PathVariable UUID id,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ReferralResponse.from(referralService.cancel(id, principal.getId()));
    }

    private List<ReferralResponse> toResponses(List<Referral> referrals) {
        return referrals.stream()
                .map(ReferralResponse::from)
                .toList();
    }
}