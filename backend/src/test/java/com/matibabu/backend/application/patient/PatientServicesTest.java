package com.matibabu.backend.application.patient;

import com.matibabu.backend.domain.patient.Gender;
import com.matibabu.backend.domain.patient.Patient;
import com.matibabu.backend.domain.patient.PatientRepository;
import com.matibabu.backend.exception.DuplicatePhoneNumberException;
import com.matibabu.backend.exception.PatientNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    private static final LocalDate DOB = LocalDate.of(1995, 6, 15);
    private static final String PHONE = "+254712345678";
    private static final String NEW_PHONE = "+254700000000";

    @Mock
    private PatientRepository patientRepository;

    private PatientService patientService;

    @BeforeEach
    void setUp() {
        patientService = new PatientService(patientRepository);
    }

    @Test
    void registerPatientSavesAndReturnsPatient() {
        when(patientRepository.existsByPhoneNumber(PHONE)).thenReturn(false);
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Patient patient = patientService.register(
                "John", "Kamau", DOB, Gender.MALE, PHONE, "Nairobi", null, null);

        assertNotNull(patient);
        assertEquals("John", patient.getFirstName());
        assertEquals("Kamau", patient.getLastName());
        assertEquals(Gender.MALE, patient.getGender());
        assertEquals(PHONE, patient.getPhoneNumber());
        assertEquals("Nairobi", patient.getAddress());
        verify(patientRepository).existsByPhoneNumber(PHONE);
        verify(patientRepository).save(any(Patient.class));
    }

    @Test
    void registerPatientThrowsExceptionWhenPhoneNumberExists() {
        when(patientRepository.existsByPhoneNumber(PHONE)).thenReturn(true);

        assertThrows(DuplicatePhoneNumberException.class, () -> patientService.register(
                "John", "Kamau", DOB, Gender.MALE, PHONE, "Nairobi", null, null));

        verify(patientRepository).existsByPhoneNumber(PHONE);
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void getByIdReturnsPatientWhenFound() {
        UUID id = UUID.randomUUID();
        when(patientRepository.findById(id)).thenReturn(Optional.of(johnKamau()));

        Patient patient = patientService.getById(id);

        assertNotNull(patient);
        assertEquals("John", patient.getFirstName());
        verify(patientRepository).findById(id);
    }

    @Test
    void getByIdThrowsExceptionWhenNotFound() {
        UUID id = UUID.randomUUID();
        when(patientRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> patientService.getById(id));
        verify(patientRepository).findById(id);
    }

    @Test
    void listReturnsPaginatedPatients() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<Patient> page = new PageImpl<>(List.of(johnKamau()), pageable, 1);
        when(patientRepository.findAll(pageable)).thenReturn(page);

        Page<Patient> result = patientService.list(pageable);

        assertNotNull(result);
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getContent().size());
        verify(patientRepository).findAll(pageable);
    }

    @Test
    void updateModifiesExistingPatient() {
        UUID id = UUID.randomUUID();
        Patient existing = johnKamau();
        when(patientRepository.findById(id)).thenReturn(Optional.of(existing));
        when(patientRepository.findByPhoneNumber(NEW_PHONE)).thenReturn(Optional.empty());
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Patient updated = updateToMombasa(id, NEW_PHONE);

        assertNotNull(updated);
        assertEquals(NEW_PHONE, updated.getPhoneNumber());
        assertEquals("Mombasa", updated.getAddress());
        verify(patientRepository).findById(id);
        verify(patientRepository).findByPhoneNumber(NEW_PHONE);
        verify(patientRepository).save(existing);
    }

    @Test
    void updateThrowsExceptionWhenPhoneNumberBelongsToAnotherPatient() {
        UUID id = UUID.randomUUID();
        Patient other = patientWithId(UUID.randomUUID(), NEW_PHONE);
        when(patientRepository.findById(id)).thenReturn(Optional.of(johnKamau()));
        when(patientRepository.findByPhoneNumber(NEW_PHONE)).thenReturn(Optional.of(other));

        assertThrows(DuplicatePhoneNumberException.class, () -> updateToMombasa(id, NEW_PHONE));

        verify(patientRepository).findById(id);
        verify(patientRepository).findByPhoneNumber(NEW_PHONE);
        verify(patientRepository, never()).save(any(Patient.class));
    }

    @Test
    void updateWithSamePhoneNumberSucceeds() {
        UUID id = UUID.randomUUID();
        Patient existing = patientWithId(id, PHONE);
        when(patientRepository.findById(id)).thenReturn(Optional.of(existing));
        when(patientRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(existing));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Patient updated = updateToMombasa(id, PHONE);

        assertNotNull(updated);
        assertEquals("Mombasa", updated.getAddress());
        verify(patientRepository).findById(id);
        verify(patientRepository).save(existing);
    }

    @Test
    void updateThrowsExceptionWhenPatientNotFound() {
        UUID id = UUID.randomUUID();
        when(patientRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class, () -> updateToMombasa(id, NEW_PHONE));
        verify(patientRepository).findById(id);
        verify(patientRepository, never()).save(any(Patient.class));
    }



    @Test
    void searchByPhoneNumberReturnsPatientWhenFound() {
        when(patientRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(johnKamau()));

        Patient patient = patientService.searchByPhoneNumber(PHONE);

        assertNotNull(patient);
        assertEquals("John", patient.getFirstName());
        assertEquals(PHONE, patient.getPhoneNumber());
        verify(patientRepository).findByPhoneNumber(PHONE);
    }

    @Test
    void searchByPhoneNumberHandlesLeadingSpaceDecodedPlus() {
        when(patientRepository.findByPhoneNumber(" 254712345678")).thenReturn(Optional.empty());
        when(patientRepository.findByPhoneNumber("254712345678")).thenReturn(Optional.empty());
        when(patientRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(johnKamau()));

        Patient patient = patientService.searchByPhoneNumber(" 254712345678");

        assertNotNull(patient);
        assertEquals(PHONE, patient.getPhoneNumber());
    }

    @Test
    void searchByPhoneNumberHandlesKenyanLocalFormat() {
        when(patientRepository.findByPhoneNumber("0712345678")).thenReturn(Optional.empty());
        when(patientRepository.findByPhoneNumber("+0712345678")).thenReturn(Optional.empty());
        when(patientRepository.findByPhoneNumber(PHONE)).thenReturn(Optional.of(johnKamau()));

        Patient patient = patientService.searchByPhoneNumber("0712345678");

        assertNotNull(patient);
        assertEquals(PHONE, patient.getPhoneNumber());
    }

    @Test
    void searchByPhoneNumberThrowsExceptionWhenNotFound() {
        when(patientRepository.findByPhoneNumber(anyString())).thenReturn(Optional.empty());

        assertThrows(PatientNotFoundException.class,
                () -> patientService.searchByPhoneNumber("+254799999999"));
    }

    private Patient johnKamau() {
        return new Patient("John", "Kamau", DOB, Gender.MALE, PHONE, "Nairobi", null, null);
    }

    private Patient patientWithId(UUID id, String phoneNumber) {
        return Patient.reconstitute(
                id, "John", "Kamau", DOB, Gender.MALE, phoneNumber, "Nairobi", null, null, null, null);
    }

    private Patient updateToMombasa(UUID id, String phoneNumber) {
        return patientService.update(
                id, "John", "Kamau", DOB, Gender.MALE, phoneNumber, "Mombasa", null, null);
    }
}