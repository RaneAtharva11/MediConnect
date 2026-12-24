package com.mediconnect.security;

import com.mediconnect.user.entity.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {
    private static final String ISSUER = "mediconnect";
    private static final String AUDIENCE = "mediconnect-api";
    private final SecretKeySpec key;
    private final JwtEncoder encoder;
    private final Duration lifetime;

    public JwtService(@Value("${JWT_SECRET:}") String secret,
                      @Value("${JWT_ACCESS_TOKEN_MINUTES:15}") int minutes) {
        // Local development can use a fresh key on each launch.
        byte[] bytes = secret.isBlank() ? new SecureRandom().generateSeed(32)
                : Base64.getDecoder().decode(secret);
        if (bytes.length < 32 || minutes < 1 || minutes > 60) {
            throw new IllegalArgumentException("Use a 32+ byte Base64 key and a 1-60 minute lifetime");
        }
        key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        lifetime = Duration.ofMinutes(minutes);
    }

    public String issue(User user) {
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(AUDIENCE))
                .subject(user.getId().toString()).id(UUID.randomUUID().toString())
                .issuedAt(now).expiresAt(now.plus(lifetime))
                .claim("ver", user.getTokenVersion()).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Bean
    JwtDecoder jwtDecoder() {
        var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(ISSUER),
                jwt -> jwt.getExpiresAt() != null && jwt.getAudience() != null
                        && jwt.getAudience().contains(AUDIENCE)
                        ? OAuth2TokenValidatorResult.success()
                        : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"))));
        return decoder;
    }
}
