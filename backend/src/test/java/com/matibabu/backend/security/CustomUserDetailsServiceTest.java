package com.matibabu.backend.security;

import com.matibabu.backend.security.entity.Clinician;
import com.matibabu.backend.security.entity.Role;
import com.matibabu.backend.security.repository.ClinicianRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    private static final String EMAIL = "clinician@matibabu.com";
    private static final String PASSWORD_HASH = "{bcrypt}$2a$12$exampleHash";

    @Mock
    private ClinicianRepository clinicianRepository;

    @InjectMocks
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void shouldLoadUserByEmail() {
        Clinician clinician = new Clinician(EMAIL, PASSWORD_HASH, Role.USER);

        when(clinicianRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(clinician));

        CustomUserDetails userDetails =
                (CustomUserDetails) customUserDetailsService.loadUserByUsername(EMAIL);

        assertEquals(clinician.getId(), userDetails.getId());
        assertEquals(EMAIL, userDetails.getUsername());
        assertEquals(PASSWORD_HASH, userDetails.getPassword());
        assertEquals("ROLE_USER",
                userDetails.getAuthorities().iterator().next().getAuthority());

        verify(clinicianRepository).findByEmail(EMAIL);
        verifyNoMoreInteractions(clinicianRepository);
    }

    @Test
    void shouldThrowExceptionWhenClinicianDoesNotExist() {
        when(clinicianRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername(EMAIL)
        );

        verify(clinicianRepository).findByEmail(EMAIL);
        verifyNoMoreInteractions(clinicianRepository);
    }
}