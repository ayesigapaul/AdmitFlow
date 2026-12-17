package com.admitflow.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.auth.StaffAccount;
import com.admitflow.auth.StaffAccountRepository;
import com.admitflow.auth.StaffRole;
import com.admitflow.testsupport.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * P3 (#18): a second institution can never see the first one's records, and gets the same 404 as for a record that
 * doesn't exist (BRD A.2, AC-1). Uses a test-only endpoint that reads a tenant record exactly as real endpoints do.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class TenantGuardTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    static final String PASSWORD = TestData.randomPassword();
    static final String PROBE = "/api/v1/test-probe/staff-accounts/";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;
    @Autowired JwtEncoder jwtEncoder;

    UUID staffOfA;
    UUID staffOfB;
    UUID institutionB;
    String tokenOfA;

    @BeforeEach
    void seed() throws Exception {
        TestData data = new TestData(jdbc, passwordEncoder, mvc, json);
        staffOfA = data.staff(data.institution("TEST-A"), "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        institutionB = data.institution("TEST-B");
        staffOfB = data.staff(institutionB, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        tokenOfA = data.signIn("TEST-A", "clerk@test.example", PASSWORD);
    }

    @Test
    void aRecordOfYourOwnInstitutionIsFound() throws Exception {
        mvc.perform(get(PROBE + staffOfA).header("Authorization", "Bearer " + tokenOfA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(staffOfA.toString()));
    }

    @Test
    void anotherInstitutionsRecordLooksExactlyLikeOneThatDoesNotExist() throws Exception {
        JsonNode otherInstitutions = notFound(PROBE + staffOfB);
        JsonNode neverExisted = notFound(PROBE + UUID.randomUUID());

        assertThat(otherInstitutions.path("code").asText()).isEqualTo("NOT_FOUND");
        assertThat(otherInstitutions).isEqualTo(neverExisted);
    }

    @Test
    void anInstitutionNamedInTheRequestIsIgnored() throws Exception {
        // the tenant comes only from the token: query parameters and headers can't switch it
        mvc.perform(get(PROBE + staffOfB).param("institutionId", institutionB.toString())
                        .header("X-Institution-Id", institutionB.toString())
                        .header("Authorization", "Bearer " + tokenOfA))
                .andExpect(status().isNotFound());
    }

    @Test
    void aTokenWithoutAnInstitutionIsRefused() throws Exception {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("admitflow").subject(staffOfA.toString())
                .issuedAt(now).expiresAt(now.plusSeconds(600)).build();   // correctly signed, but no institutionId
        String token = jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        mvc.perform(get(PROBE + staffOfA).header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errors[0].code").value("UNAUTHENTICATED"));
    }

    private JsonNode notFound(String path) throws Exception {
        String body = mvc.perform(get(path).header("Authorization", "Bearer " + tokenOfA))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString();
        ObjectNode error = (ObjectNode) json.readTree(body).at("/errors/0");
        error.remove("id");   // request ID differs; everything else must be identical
        return error;
    }

    /** Test-only endpoint, read the way every real endpoint must: tenant from the token, 404 otherwise. */
    @TestConfiguration
    static class ProbeConfig {
        @Bean
        Probe probe(StaffAccountRepository staffAccounts) {
            return new Probe(staffAccounts);
        }
    }

    @RestController
    static class Probe {
        private final StaffAccountRepository staffAccounts;

        Probe(StaffAccountRepository staffAccounts) {
            this.staffAccounts = staffAccounts;
        }

        @GetMapping(PROBE + "{id}")
        Map<String, Object> get(@PathVariable UUID id) {
            StaffAccount staff = CurrentTenant.require(
                    staffAccounts.findByInstitutionIdAndId(CurrentTenant.institutionId(), id));
            return Map.of("id", staff.getId());
        }
    }
}
