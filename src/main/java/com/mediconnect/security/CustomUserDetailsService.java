package com.mediconnect.security;

import com.mediconnect.user.entity.AccountStatus;
import com.mediconnect.user.repository.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CustomUserDetailsService {
    private final UserRepository users;

    public CustomUserDetailsService(UserRepository users) {
        this.users = users;
    }

    // Spring calls this only after validating the signature and claims.
    public JwtAuthenticationToken authenticate(Jwt jwt) {
        UUID id;
        try {
            id = UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException ex) {
            throw new InvalidBearerTokenException("Invalid subject");
        }
        var user = users.findById(id)
                .filter(u -> u.getAccountStatus() == AccountStatus.ACTIVE)
                .filter(u -> Long.toString(u.getTokenVersion()).equals(jwt.getClaimAsString("ver")))
                .orElseThrow(() -> new InvalidBearerTokenException("Invalid account or session"));
        var authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        return new JwtAuthenticationToken(jwt, List.of(authority));
    }
}
