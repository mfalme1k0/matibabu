package com.matibabu.backend.api.patient;

import com.matibabu.backend.application.patient.DeletePatientService;
import com.matibabu.backend.application.patient.GetPatientService;
import com.matibabu.backend.application.patient.ListPatientsService;
import com.matibabu.backend.application.patient.RegisterPatientService;
import com.matibabu.backend.application.patient.SearchPatientByPhoneNumberService;
import com.matibabu.backend.application.patient.UpdatePatientService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final RegisterPatientService registerPatientService;
    private final GetPatientService getPatientService;
    private final ListPatientsService listPatientsService;
    private final UpdatePatientService updatePatientService;
    private final DeletePatientService deletePatientService;
    private final SearchPatientByPhoneNumberService searchPatientByPhoneNumberService;

    public PatientController(
            RegisterPatientService registerPatientService,
            GetPatientService getPatientService,
            ListPatientsService listPatientsService,
            UpdatePatientService updatePatientService,
            DeletePatientService deletePatientService,
            SearchPatientByPhoneNumberService searchPatientByPhoneNumberService
    ) {
        this.registerPatientService = registerPatientService;
        this.getPatientService = getPatientService;
        this.listPatientsService = listPatientsService;
        this.updatePatientService = updatePatientService;
        this.deletePatientService = deletePatientService;
        this.searchPatientByPhoneNumberService = searchPatientByPhoneNumberService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse register(
            @Valid @RequestBody RegisterPatientRequest request
    ) {
        return PatientResponse.from(
                registerPatientService.register(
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
        return PatientResponse.from(
                getPatientService.getById(id)
        );
    }

    @GetMapping
    public Page<PatientResponse> list(
            @PageableDefault(page = 0, size = 20) Pageable pageable
    ) {
        return listPatientsService.list(pageable)
                .map(PatientResponse::from);
    }

    @PutMapping("/{id}")
    public PatientResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdatePatientRequest request
    ) {
        return PatientResponse.from(
                updatePatientService.update(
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

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        deletePatientService.delete(id);
    }

    @GetMapping("/search")
    public PatientResponse searchByPhoneNumber(
            @RequestParam(value = "phoneNumber", required = false) String phoneNumber,
            @RequestParam(value = "phone", required = false) String phone,
            @RequestParam(value = "q", required = false) String q,
            @RequestParam(value = "query", required = false) String queryParam
    ) {
        String query = phoneNumber != null ? phoneNumber : (phone != null ? phone : (q != null ? q : queryParam));
        if (query == null || query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parameter 'phoneNumber' is required");
        }
        return PatientResponse.from(
                searchPatientByPhoneNumberService.searchByPhoneNumber(query)
        );
    }

    @GetMapping("/phone/{phoneNumber}")
    public PatientResponse getByPhoneNumber(@PathVariable String phoneNumber) {
        return PatientResponse.from(
                searchPatientByPhoneNumberService.searchByPhoneNumber(phoneNumber)
        );
    }
}