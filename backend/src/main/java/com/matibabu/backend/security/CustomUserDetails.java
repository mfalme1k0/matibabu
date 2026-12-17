
package com.matibabu.backend.security;

import com.matibabu.backend.security.entity.Clinician;
import com.matibabu.backend.security.entity.Role;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

// Provides the clinician's authentication details without retaining the JPA entity.
// Implements CredentialsContainer to allow Spring Security to erase the password after successful authentication.
public class CustomUserDetails implements UserDetails, CredentialsContainer {

    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final String email;
    private final Role role;

    // Excluded from session serialization and cleared after authentication.
    private transient String password;

    // Creates the security principal from a persisted clinician.
    public CustomUserDetails(Clinician clinician) {
        this.id = clinician.getId();
        this.email = clinician.getEmail();
        this.role = clinician.getRole();
        this.password = clinician.getPassword();
    }

    public UUID getId() {
        return id;
    }

    // Returns the clinician's granted role as a Spring Security authority.
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        String authority = "ROLE_" + role.name();
        return List.of(new SimpleGrantedAuthority(authority));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public String getPassword() {
        return password;
    }

    // Clears authentication credentials after they are no longer needed.
    @Override
    public void eraseCredentials() {
        password = null;
    }
}