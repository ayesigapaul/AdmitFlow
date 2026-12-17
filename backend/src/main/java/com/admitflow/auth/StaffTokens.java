package com.admitflow.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Issues the access tokens for staff and applicants. */
@Component
public class StaffTokens {

    /** Claim names. The tenant guard (P3) reads the institution from {@link #INSTITUTION}, never from the request. */
    public static final String INSTITUTION = "institutionId";
    public static final String ROLES = "roles";
    public static final String KIND = "kind";

    private final JwtEncoder encoder;
    private final Duration lifetime;

    StaffTokens(JwtEncoder encoder, @Value("${admitflow.auth.token-lifetime:PT8H}") Duration lifetime) {
        this.encoder = encoder;
        this.lifetime = lifetime;
    }

    public StaffSession issue(StaffAccount staff, List<StaffRole> roles) {
        AccessToken token = sign("STAFF", staff.getInstitutionId(), staff.getId(),
                roles.stream().map(Enum::name).toList());
        return new StaffSession(token.sessionId(), token.value(), token.expiresAt(), staff.getId(),
                staff.getFullName(), roles);
    }

    /** Signs a token for any kind of user. {@code roles} decide which endpoints it opens. */
    public AccessToken sign(String kind, UUID institutionId, UUID userId, List<String> roles) {
        Instant now = Instant.now();
        UUID sessionId = UUID.randomUUID();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("admitflow")
                .id(sessionId.toString())
                .subject(userId.toString())
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .claim(KIND, kind)
                .claim(INSTITUTION, institutionId.toString())
                .claim(ROLES, roles)
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new AccessToken(sessionId, token, claims.getExpiresAt());
    }

    public record AccessToken(UUID sessionId, String value, Instant expiresAt) {
    }

    public record StaffSession(UUID sessionId, String accessToken, Instant expiresAt, UUID staffAccountId,
                               String fullName, List<StaffRole> roles) {
    }
}
