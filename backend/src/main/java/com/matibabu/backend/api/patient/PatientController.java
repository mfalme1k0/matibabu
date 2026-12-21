package com.matibabu.backend.api.patient;

import com.matibabu.backend.application.patient.PatientService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;
import java.util.UUID;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(
            PatientService patientService
    ) {
        this.patientService = patientService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse register(@Valid @RequestBody RegisterPatientRequest request) {
        return PatientResponse.from(
                patientService.register(
                        request.firstName(),
                        request.lastName(),
                        request.dateOfBirth(),
                        request.gender(),
                        request.phoneNumber(),
                        request.address(),
                        request.nationalId(),
                        request.birthCertificateNumber()
                )
        );
    }

    @GetMapping("/{id}")
    public PatientResponse getById(@PathVariable UUID id) {
        return PatientResponse.from(patientService.getById(id));
    }

    @GetMapping
    public Page<PatientResponse> list(
            @PageableDefault(page = 0, size = 20) Pageable pageable
    ) {
        return patientService.list(pageable)
                .map(PatientResponse::from);
    }

    @PutMapping("/{id}")
    public PatientResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePatientRequest request
    ) {
        return PatientResponse.from(
                patientService.update(
                        id,
                        request.firstName(),
                        request.lastName(),
                        request.dateOfBirth(),
                        request.gender(),
                        request.phoneNumber(),
                        request.address(),
                        request.nationalId(),
                        request.birthCertificateNumber()
                )
        );
    }


    @GetMapping("/search")
    public PatientResponse searchByPhoneNumber(
            @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "query", required = false) String queryParam
    ) {
        String query = Stream.of(phoneNumber, phone, q, queryParam)
                .filter(Objects::nonNull)
                .findFirst()
                .filter(value -> !value.isBlank())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Parameter 'phoneNumber' is required"));

        return findByPhoneNumber(query);
    }

    @GetMapping("/phone/{phoneNumber}")
    public PatientResponse getByPhoneNumber(@PathVariable String phoneNumber) {
        return findByPhoneNumber(phoneNumber);
    }

    private PatientResponse findByPhoneNumber(String phoneNumber) {
        return PatientResponse.from(patientService.searchByPhoneNumber(phoneNumber));
    }
}