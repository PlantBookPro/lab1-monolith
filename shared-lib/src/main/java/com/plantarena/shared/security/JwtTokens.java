package com.plantarena.shared.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

public final class JwtTokens {
    private static final String ISSUER = "plant-arena";
    public static final long TTL_SECONDS = 900;

    private final NimbusJwtEncoder encoder;
    private final NimbusJwtDecoder decoder;

    public JwtTokens(String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length == 0) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        }
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must be at least 32 bytes");
        }
        var key = new SecretKeySpec(bytes, "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public String issue(UUID userId, Instant now) {
        var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(userId.toString())
            .issuedAt(now).expiresAt(now.plusSeconds(TTL_SECONDS)).build();
        return encoder
            .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
    }

    public UUID subject(String authorization) {
        try {
            if (!authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
                throw new IllegalArgumentException();
            }
            return UUID.fromString(decoder.decode(authorization.substring(7)).getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            throw new NotIdentifiedException("Недействительный токен доступа");
        }
    }
}
