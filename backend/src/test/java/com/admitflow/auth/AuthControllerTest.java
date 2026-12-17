package com.admitflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.api.jsonapi.JsonApi;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** P2 (#17): staff login on a real PostgreSQL. All people, logins and passwords are invented. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional   // each test's seed data is rolled back
@ExtendWith(OutputCaptureExtension.class)
class AuthControllerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    // random per run: no password-like literals in the code (and the secret scanner stays meaningful)
    static final String PASSWORD = "pw-" + UUID.randomUUID();
    static final String OTHER_PASSWORD = "pw-" + UUID.randomUUID();

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;

    @BeforeEach
    void seed() {
        UUID a = institution("TEST-A");
        for (StaffRole role : StaffRole.values()) {
            staff(a, role.name().toLowerCase() + "@test.example", PASSWORD, "ACTIVE", role);
        }
        staff(a, "disabled@test.example", PASSWORD, "DISABLED", StaffRole.VERIFIER);
        // same login in another institution, with another password
        staff(institution("TEST-B"), "verifier@test.example", OTHER_PASSWORD, "ACTIVE", StaffRole.VERIFIER);
    }

    @ParameterizedTest
    @EnumSource(StaffRole.class)
    void eachRoleCanSignIn(StaffRole role) throws Exception {
        login("TEST-A", role.name().toLowerCase() + "@test.example", PASSWORD, JsonApi.MEDIA_TYPE)
                .andExpect(status().isCreated())
                .andExpect(content().contentType(JsonApi.MEDIA))
                .andExpect(jsonPath("$.data.type").value("sessions"))
                .andExpect(jsonPath("$.data.attributes.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.attributes.accessToken", not(emptyString())))
                .andExpect(jsonPath("$.data.relationships.staffAccount.data.type").value("staff-accounts"))
                .andExpect(jsonPath("$.included[0].attributes.roles[0]").value(role.name()));
    }

    @Test
    void everyFailureLooksExactlyTheSame() throws Exception {
        List<JsonNode> failures = List.of(
                failedLogin("TEST-A", "verifier@test.example", "wrong-password"),
                failedLogin("TEST-A", "nobody@test.example", PASSWORD),
                failedLogin("NO-SUCH-PLACE", "verifier@test.example", PASSWORD),
                failedLogin("TEST-A", "disabled@test.example", PASSWORD),
                failedLogin("TEST-A", "verifier@test.example", OTHER_PASSWORD));   // other institution's password

        JsonNode first = failures.get(0);
        assertThat(first.path("code").asText()).isEqualTo("INVALID_CREDENTIALS");
        assertThat(failures).allSatisfy(f -> assertThat(f).isEqualTo(first));
    }

    @Test
    void loginIgnoresCaseAndSpacesInLoginAndInstitutionCode() throws Exception {
        login(" test-a ", "  Verifier@Test.Example ", PASSWORD, JsonApi.MEDIA_TYPE).andExpect(status().isCreated());
    }

    @Test
    void theTokenOpensTheApi() throws Exception {
        String token = tokenFor("verifier@test.example");

        // no such record (and no such endpoint yet): past the security check, so 404 rather than 401
        mvc.perform(get("/api/v1/applications/" + UUID.randomUUID()).header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errors[0].code").value("NOT_FOUND"));
    }

    @Test
    void aBadTokenGetsAJsonApi401WithTheRequestId() throws Exception {
        ResultActions result = mvc.perform(get("/api/v1/applications/" + UUID.randomUUID())
                        .header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(JsonApi.MEDIA))
                .andExpect(jsonPath("$.errors[0].status").value("401"))
                .andExpect(jsonPath("$.errors[0].code").value("UNAUTHENTICATED"));
        String requestId = result.andReturn().getResponse().getHeader("X-Request-Id");
        result.andExpect(jsonPath("$.errors[0].id").value(requestId));
    }

    @Test
    void aMissingPasswordIs422PointingAtTheField() throws Exception {
        ObjectNode body = loginBody("TEST-A", "verifier@test.example", PASSWORD);
        ((ObjectNode) body.at("/data/attributes")).remove("password");

        mvc.perform(post("/api/v1/auth/login").contentType(JsonApi.MEDIA).content(body.toString()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors[0].source.pointer").value("/data/attributes/password"));
    }

    @Test
    void theWrongResourceTypeIs409() throws Exception {
        ObjectNode body = loginBody("TEST-A", "verifier@test.example", PASSWORD);
        ((ObjectNode) body.get("data")).put("type", "applications");

        mvc.perform(post("/api/v1/auth/login").contentType(JsonApi.MEDIA).content(body.toString()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("TYPE_MISMATCH"));
    }

    @Test
    void plainJsonClientsAreAccepted() throws Exception {
        login("TEST-A", "verifier@test.example", PASSWORD, MediaType.APPLICATION_JSON_VALUE)
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void passwordsNeverReachTheLogs(CapturedOutput output) throws Exception {
        login("TEST-A", "verifier@test.example", PASSWORD, JsonApi.MEDIA_TYPE);
        failedLogin("TEST-A", "verifier@test.example", OTHER_PASSWORD);

        assertThat(output.getAll()).doesNotContain(PASSWORD).doesNotContain(OTHER_PASSWORD);
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    private ResultActions login(String institution, String login, String password, String mediaType) throws Exception {
        return mvc.perform(post("/api/v1/auth/login")
                .contentType(mediaType).accept(mediaType)
                .content(loginBody(institution, login, password).toString()));
    }

    private JsonNode failedLogin(String institution, String login, String password) throws Exception {
        String body = login(institution, login, password, JsonApi.MEDIA_TYPE)
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        ObjectNode error = (ObjectNode) json.readTree(body).at("/errors/0");
        error.remove("id");   // the request ID differs per request; everything else must be identical
        return error;
    }

    private String tokenFor(String login) throws Exception {
        String body = login("TEST-A", login, PASSWORD, JsonApi.MEDIA_TYPE).andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/attributes/accessToken").asText();
    }

    private ObjectNode loginBody(String institution, String login, String password) {
        ObjectNode body = json.createObjectNode();
        ObjectNode data = body.putObject("data").put("type", "sessions");
        data.putObject("attributes")
                .put("institutionCode", institution).put("loginIdentifier", login).put("password", password);
        return body;
    }

    private UUID institution(String code) {
        return jdbc.queryForObject("INSERT INTO admitflow.institution (institution_code, legal_name, display_name)"
                + " VALUES (?, ?, ?) RETURNING institution_id", UUID.class, code, code + " Institute", code);
    }

    private void staff(UUID institution, String login, String password, String status, StaffRole role) {
        UUID id = jdbc.queryForObject("INSERT INTO admitflow.staff_account (institution_id, full_name, login_identifier,"
                + " login_identifier_normalized, password_hash, account_status) VALUES (?, ?, ?, ?, ?, ?)"
                + " RETURNING staff_account_id", UUID.class,
                institution, "Test " + role, login, login, passwordEncoder.encode(password), status);
        jdbc.update("INSERT INTO admitflow.staff_role_assignment (institution_id, staff_account_id, role_code)"
                + " VALUES (?, ?, ?)", institution, id, role.name());
    }
}
