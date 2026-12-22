package com.matibabu.backend.application.patient;

import com.matibabu.backend.domain.patient.Gender;
import com.matibabu.backend.domain.patient.Patient;
import com.matibabu.backend.domain.patient.PatientRepository;
import com.matibabu.backend.exception.DuplicatePhoneNumberException;
import com.matibabu.backend.exception.PatientNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public Patient register(
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            Gender gender,
            String phoneNumber,
            String address,
            String nationalId,
            String birthCertificateNumber
    ) {
        if (patientRepository.existsByPhoneNumber(phoneNumber)) {
            throw new DuplicatePhoneNumberException(phoneNumber);
        }

        Patient patient = new Patient(
                firstName,
                lastName,
                dateOfBirth,
                gender,
                phoneNumber,
                address,
                nationalId,
                birthCertificateNumber
        );

        return patientRepository.save(patient);
    }

    public Page<Patient> list(Pageable pageable) {
        return patientRepository.findAll(pageable);
    }

    public Patient getById(UUID id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new PatientNotFoundException(id));
    }

    public Patient update(
            UUID id,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            Gender gender,
            String phoneNumber,
            String address,
            String nationalId,
            String birthCertificateNumber
    ) {
        Patient patient = getById(id);
        ensurePhoneNumberNotUsedByAnother(phoneNumber, id);

        patient.update(
                firstName,
                lastName,
                dateOfBirth,
                gender,
                phoneNumber,
                address,
                nationalId,
                birthCertificateNumber
        );

        return patientRepository.save(patient);
    }

    public Patient searchByPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isBlank()) {
            throw new PatientNotFoundException("Patient not found with empty phone number");
        }

        for (String candidate : generateSearchCandidates(phoneNumber)) {
            Optional<Patient> patient = patientRepository.findByPhoneNumber(candidate);
            if (patient.isPresent()) {
                return patient.get();
            }
        }

        throw new PatientNotFoundException("Patient not found with phone number: " + phoneNumber);
    }

    private void ensurePhoneNumberNotUsedByAnother(String phoneNumber, UUID patientId) {
        patientRepository.findByPhoneNumber(phoneNumber)
                .filter(existing -> !existing.getId().equals(patientId))
                .ifPresent(existing -> {
                    throw new DuplicatePhoneNumberException(phoneNumber);
                });
    }

    private Set<String> generateSearchCandidates(String raw) {
        Set<String> candidates = new LinkedHashSet<>();
        candidates.add(raw);
        candidates.add(raw.trim());

        // Handle URL-decoded '+' that turns into a leading space (e.g., " 254712345678")
        String trimmed = raw.trim();
        if (raw.startsWith(" ") && !trimmed.startsWith("+")) {
            candidates.add("+" + trimmed);
        }

        // Clean digits and '+'
        String cleaned = raw.replaceAll("[^0-9+]", "");
        if (!cleaned.isEmpty()) {
            candidates.add(cleaned);
            if (!cleaned.startsWith("+")) {
                candidates.add("+" + cleaned);
            } else {
                candidates.add(cleaned.substring(1));
            }
        }

        // Handle Kenyan local (07...) vs international (+2547... / 2547...) formats
        if (cleaned.startsWith("0") && cleaned.length() >= 9) {
            candidates.add("+254" + cleaned.substring(1));
            candidates.add("254" + cleaned.substring(1));
        } else if (cleaned.startsWith("+254") && cleaned.length() >= 12) {
            candidates.add("0" + cleaned.substring(4));
            candidates.add(cleaned.substring(1));
        } else if (cleaned.startsWith("254") && cleaned.length() >= 11) {
            candidates.add("0" + cleaned.substring(3));
            candidates.add("+" + cleaned);
        }

        return candidates;
    }
}