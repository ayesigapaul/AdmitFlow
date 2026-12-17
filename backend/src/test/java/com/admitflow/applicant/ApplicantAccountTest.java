package com.admitflow.applicant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.testsupport.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * P4 (#19): applicants register and sign in. Not @Transactional, because the concurrency test needs real commits;
 * each test uses its own new institutions instead. All people are invented.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class ApplicantAccountTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    static final String PASSWORD = TestData.randomPassword();
    static final String NAME = "Asha Testcase";
    static final String MOBILE = "9000000001";
    static final String EMAIL = "asha@test.example";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;
    @Autowired JwtDecoder jwtDecoder;

    String codeA = "A-" + UUID.randomUUID().toString().substring(0, 8);
    String codeB = "B-" + UUID.randomUUID().toString().substring(0, 8);
    UUID institutionA;

    @BeforeEach
    void seed() {
        TestData data = new TestData(jdbc, passwordEncoder, mvc, json);
        institutionA = data.institution(codeA);
        data.institution(codeB);
    }

    @ParameterizedTest
    @ValueSource(strings = {"9000000001", "+91 90000-00001", "09000000001", " Asha@Test.Example "})
    void aRegisteredApplicantSignsInWithMobileOrEmail(String login) throws Exception {
        String id = json.readTree(register(codeA, MOBILE, EMAIL).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString()).at("/data/id").asText();

        String body = login(codeA, login, PASSWORD).andExpect(status().isCreated())
                .andExpect(jsonPath("$.included[0].attributes.fullName").value(NAME))
                .andReturn().getResponse().getContentAsString();
        Jwt token = jwtDecoder.decode(json.readTree(body).at("/data/attributes/accessToken").asText());

        assertThat(token.getSubject()).isEqualTo(id);
        assertThat(token.getClaimAsString("institutionId")).isEqualTo(institutionA.toString());
        assertThat(token.getClaimAsStringList("roles")).containsExactly("APPLICANT");
    }

    @Test
    void aDuplicateMobileOrEmailIsRefusedWithinOneInstitutionOnly() throws Exception {
        register(codeA, MOBILE, EMAIL).andExpect(status().isCreated());

        register(codeA, "+91 " + MOBILE, "other@test.example").andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("DUPLICATE_APPLICANT"));
        register(codeA, "9000000002", EMAIL.toUpperCase()).andExpect(status().isConflict());
        register(codeB, MOBILE, EMAIL).andExpect(status().isCreated());
    }

    @Test
    void registrationsAtTheSameMomentCreateOneAccount() throws Exception {
        Callable<Integer> attempt = () -> register(codeA, MOBILE, EMAIL).andReturn().getResponse().getStatus();
        List<Integer> statuses;
        try (ExecutorService pool = Executors.newFixedThreadPool(5)) {
            statuses = pool.invokeAll(List.of(attempt, attempt, attempt, attempt, attempt)).stream()
                    .map(ApplicantAccountTest::result).sorted().toList();
        }
        assertThat(statuses).containsExactly(201, 409, 409, 409, 409);
    }

    @Test
    void someoneFromLastYearsFileCanStillRegister() throws Exception {
        jdbc.update("INSERT INTO admitflow.applicant (institution_id, full_name, mobile_number, mobile_normalized)"
                + " VALUES (?, ?, ?, ?)", institutionA, NAME, MOBILE, "+91" + MOBILE);

        login(codeA, MOBILE, PASSWORD).andExpect(status().isUnauthorized());
        register(codeA, MOBILE, EMAIL).andExpect(status().isCreated());
        login(codeA, MOBILE, PASSWORD).andExpect(status().isCreated());
    }

    @Test
    void everyFailedSignInLooksTheSame() throws Exception {
        register(codeA, MOBILE, EMAIL).andExpect(status().isCreated());

        JsonNode wrongPassword = failedLogin(codeA, MOBILE, TestData.randomPassword());
        assertThat(wrongPassword.path("code").asText()).isEqualTo("INVALID_CREDENTIALS");
        assertThat(List.of(
                failedLogin(codeA, "9000000009", PASSWORD),
                failedLogin(codeA, "not a login", PASSWORD),
                failedLogin(codeB, MOBILE, PASSWORD),   // registered with the other institution only
                failedLogin("NO-SUCH-PLACE", MOBILE, PASSWORD))).containsOnly(wrongPassword);
    }

    @ParameterizedTest
    @CsvSource({"mobileNumber,12345", "mobileNumber,5000000001", "email,not-an-email", "password,short", "fullName,''"})
    void anInvalidFieldIs422PointingAtIt(String field, String value) throws Exception {
        ObjectNode body = registration(codeA, MOBILE, EMAIL);
        ((ObjectNode) body.at("/data/attributes")).put(field, value);

        send("/api/v1/applicants", body).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].source.pointer").value("/data/attributes/" + field));
    }

    @Test
    void aPasswordOver72BytesIs422() throws Exception {
        ObjectNode body = registration(codeA, MOBILE, EMAIL);
        ((ObjectNode) body.at("/data/attributes")).put("password", "\u0905".repeat(30));   // 30 characters, 90 bytes

        send("/api/v1/applicants", body).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void anUnknownInstitutionIs404() throws Exception {
        register("NO-SUCH-PLACE", MOBILE, EMAIL).andExpect(status().isNotFound());
    }

    @Test
    void personalDataNeverReachesTheLogs(CapturedOutput output) throws Exception {
        register(codeA, MOBILE, EMAIL);
        register(codeA, MOBILE, EMAIL);
        register(codeA, MOBILE + "99", EMAIL);
        login(codeA, MOBILE, PASSWORD);
        login(codeA, EMAIL, TestData.randomPassword());

        assertThat(output.getAll()).doesNotContain(NAME, MOBILE, EMAIL, PASSWORD);
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    private static int result(Future<Integer> future) {
        try {
            return future.get();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private ObjectNode registration(String institution, String mobile, String email) {
        ObjectNode body = json.createObjectNode();
        body.putObject("data").put("type", "applicants").putObject("attributes")
                .put("institutionCode", institution).put("fullName", NAME).put("mobileNumber", mobile)
                .put("email", email).put("password", PASSWORD);
        return body;
    }

    private ResultActions register(String institution, String mobile, String email) throws Exception {
        return send("/api/v1/applicants", registration(institution, mobile, email));
    }

    private ResultActions login(String institution, String login, String password) throws Exception {
        return send("/api/v1/auth/applicant-login",
                new TestData(jdbc, passwordEncoder, mvc, json).loginBody(institution, login, password));
    }

    private JsonNode failedLogin(String institution, String login, String password) throws Exception {
        String body = login(institution, login, password).andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        ObjectNode error = (ObjectNode) json.readTree(body).at("/errors/0");
        error.remove("id");   // request ID differs; everything else must be identical
        return error;
    }

    private ResultActions send(String path, ObjectNode body) throws Exception {
        return mvc.perform(post(path).contentType(JsonApi.MEDIA).content(body.toString()));
    }
}
