package com.matibabu.backend.security;

import com.matibabu.backend.security.entity.Clinician;
import com.matibabu.backend.security.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class CustomUserDetailsTest {

    private static final String EMAIL = "clinician@matibabu.com";
    private static final String PASSWORD_HASH = "{bcrypt}$2a$12$exampleHash";

    @Test
    void shouldCopyClinicianDetails() {
        Clinician clinician = new Clinician(EMAIL, PASSWORD_HASH, Role.USER);

        CustomUserDetails userDetails = new CustomUserDetails(clinician);

        assertEquals(clinician.getId(), userDetails.getId());
        assertEquals(EMAIL, userDetails.getUsername());
        assertEquals(PASSWORD_HASH, userDetails.getPassword());
        assertEquals(
                new SimpleGrantedAuthority("ROLE_USER"),
                userDetails.getAuthorities().iterator().next()
        );
    }

    @Test
    void shouldReturnCorrectAuthorityForEachRole() {
        for (Role role : Role.values()) {
            Clinician clinician = new Clinician(EMAIL, PASSWORD_HASH, role);

            CustomUserDetails userDetails = new CustomUserDetails(clinician);

            assertEquals(
                    new SimpleGrantedAuthority("ROLE_" + role.name()),
                    userDetails.getAuthorities().iterator().next()
            );
        }
    }

    @Test
    void shouldErasePasswordCredentials() {
        Clinician clinician = new Clinician(EMAIL, PASSWORD_HASH, Role.USER);
        CustomUserDetails userDetails = new CustomUserDetails(clinician);

        userDetails.eraseCredentials();

        assertNull(userDetails.getPassword());
    }

    @Test
    void shouldPreserveIdentityAndRoleButExcludePasswordWhenSerialized()
            throws Exception {

        Clinician clinician = new Clinician(EMAIL, PASSWORD_HASH, Role.ADMIN);
        CustomUserDetails original = new CustomUserDetails(clinician);

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (ObjectOutputStream objectOutput =
                     new ObjectOutputStream(output)) {
            objectOutput.writeObject(original);
        }

        CustomUserDetails restored;

        try (ObjectInputStream objectInput = new ObjectInputStream(
                new ByteArrayInputStream(output.toByteArray()))) {
            restored = (CustomUserDetails) objectInput.readObject();
        }

        assertEquals(original.getId(), restored.getId());
        assertEquals(EMAIL, restored.getUsername());
        assertEquals(Role.ADMIN, restored.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .map(authority -> authority.substring("ROLE_".length()))
                .map(Role::valueOf)
                .findFirst()
                .orElseThrow());

        assertNull(restored.getPassword());
    }
}