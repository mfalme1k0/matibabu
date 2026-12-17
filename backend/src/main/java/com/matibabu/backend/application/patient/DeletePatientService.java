package com.matibabu.backend.application.patient;

import com.matibabu.backend.domain.patient.PatientRepository;
import com.matibabu.backend.exception.PatientNotFoundException;
import org.springframework.stereotype.Service;

import java.util.UUID;
@Service

public class DeletePatientService {

    private final PatientRepository patientRepository;

    public DeletePatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public void delete(UUID id) {
        if (!patientRepository.existsById(id)) {
            throw new PatientNotFoundException(id);
        }
        patientRepository.deleteById(id);
    }
}
