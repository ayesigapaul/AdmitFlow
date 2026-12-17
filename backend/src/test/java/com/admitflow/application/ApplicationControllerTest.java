package com.admitflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.auth.StaffRole;
import com.admitflow.testsupport.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * P5 (#20): one test per rule for submitting and reading an application (BRD R4, R5, R8, Rule 4, AC-1).
 * Not @Transactional, because the concurrency test needs real commits; each test uses its own new institutions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@ExtendWith(OutputCaptureExtension.class)
class ApplicationControllerTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    static final String PASSWORD = TestData.randomPassword();
    static final String APPLICATIONS = "/api/v1/applications";

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;

    TestData data;
    String codeA = "A-" + UUID.randomUUID().toString().substring(0, 8);
    String codeB = "B-" + UUID.randomUUID().toString().substring(0, 8);
    UUID a;
    UUID b;
    UUID cycle;
    UUID open;
    UUID obc;
    UUID cse;
    UUID it;
    String asha;

    @BeforeEach
    void seed() throws Exception {
        data = new TestData(jdbc, passwordEncoder, mvc, json);
        a = data.institution(codeA);
        b = data.institution(codeB);
        cycle = data.openCycle(a);
        open = data.category(a, "OPEN", "OPEN");
        obc = data.category(a, "OBC", "RESERVED");
        cse = data.cycleBranch(a, cycle, "CSE");
        it = data.cycleBranch(a, cycle, "IT");
        data.documentRule(a, cycle, null, data.documentType(a, "CET_SCORE_CARD"));
        UUID caste = data.documentType(a, "CASTE_CERTIFICATE");
        data.documentRule(a, cycle, obc, caste);
        asha = data.applicant(codeA, "9000000001", "asha@test.example", PASSWORD);
    }

    @Test
    void aSubmittedApplicationKeepsItsBranchOrder() throws Exception {
        String location = submit(asha, form("ROLL-1", open, it, cse)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attributes.status").value("SUBMITTED"))
                .andExpect(jsonPath("$.data.attributes.applicationNumber").value("APP-000001"))
                .andReturn().getResponse().getHeader("Location");

        String body = read(asha, location + "?include=preferences,category").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.attributes.cetPercentile").value(97.841))
                .andExpect(jsonPath("$.data.relationships.preferredBranches.data[0].id").value(it.toString()))
                .andExpect(jsonPath("$.data.relationships.preferredBranches.data[1].id").value(cse.toString()))
                .andReturn().getResponse().getContentAsString();
        JsonNode included = json.readTree(body).path("included");
        assertThat(included.findValuesAsText("branchCode")).containsExactly("IT", "CSE");
        assertThat(included.findValuesAsText("code")).containsExactly("OPEN");
        assertThat(jdbc.queryForObject("SELECT date_of_birth::text FROM admitflow.applicant WHERE institution_id = ?",
                String.class, a)).isEqualTo("2008-10-07");
    }

    @Test
    void documentsDependOnTheCategory() throws Exception {
        String ravi = data.applicant(codeA, "9000000002", "ravi@test.example", PASSWORD);

        assertThat(documentsOf(asha, submitted(asha, form("ROLL-1", open, cse)))).containsExactly("CET_SCORE_CARD");
        assertThat(documentsOf(ravi, submitted(ravi, form("ROLL-2", obc, cse))))
                .containsExactly("CASTE_CERTIFICATE", "CET_SCORE_CARD");
    }

    @Test
    void aDocumentAskedByTwoRulesGetsOneSlot() throws Exception {
        UUID card = jdbc.queryForObject("SELECT document_type_id FROM admitflow.document_type"
                + " WHERE institution_id = ? AND document_code = 'CET_SCORE_CARD'", UUID.class, a);
        data.documentRule(a, cycle, open, card);

        assertThat(documentsOf(asha, submitted(asha, form("ROLL-1", open, cse)))).containsExactly("CET_SCORE_CARD");
    }

    @Test
    void moreThanFiveRepeatedOrNoBranchesAreRefused() throws Exception {
        UUID[] six = new UUID[6];
        for (int i = 0; i < six.length; i++) {
            six[i] = data.cycleBranch(a, cycle, "B" + i);
        }
        submit(asha, form("ROLL-1", open, six)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].code").value("TOO_MANY_PREFERENCES"));
        submit(asha, form("ROLL-1", open, cse, cse)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].source.pointer").value("/data/relationships/preferredBranches"));
        submit(asha, form("ROLL-1", open)).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void branchesAndCategoryMustBelongToTheOpenCycleOfThisInstitution() throws Exception {
        UUID oldCycle = jdbc.queryForObject("INSERT INTO admitflow.admission_cycle (institution_id, cycle_label,"
                + " cycle_status) VALUES (?, '2026', 'CLOSED') RETURNING admission_cycle_id", UUID.class, a);

        JsonNode unknown = notFound(submit(asha, form("ROLL-1", open, UUID.randomUUID())));
        assertThat(List.of(
                notFound(submit(asha, form("ROLL-1", open, cse, data.cycleBranch(a, oldCycle, "OLD")))),
                notFound(submit(asha, form("ROLL-1", open, data.cycleBranch(b, data.openCycle(b), "CSE")))),
                notFound(submit(asha, form("ROLL-1", data.category(b, "OPEN", "OPEN"), cse))))).containsOnly(unknown);
    }

    @Test
    void aSecondApplicationOrARepeatedCetRollIsRefused() throws Exception {
        submitted(asha, form("ROLL-1", open, cse));
        String ravi = data.applicant(codeA, "9000000002", "ravi@test.example", PASSWORD);

        submit(asha, form("ROLL-9", open, cse)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("DUPLICATE_APPLICATION"));
        submit(ravi, form(" roll-1 ", open, cse)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("DUPLICATE_APPLICATION"));
        // refused attempts use up no number
        submit(ravi, form("ROLL-2", open, cse)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.attributes.applicationNumber").value("APP-000002"));
    }

    @Test
    void submissionsAtTheSameMomentCreateOneApplication() throws Exception {
        Callable<Integer> attempt = () -> submit(asha, form("ROLL-1", open, cse)).andReturn().getResponse().getStatus();
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            List<Future<Integer>> results = pool.invokeAll(List.of(attempt, attempt, attempt, attempt));
            int created = 0;
            for (Future<Integer> result : results) {
                assertThat(result.get()).isIn(201, 409);
                created += result.get() == 201 ? 1 : 0;
            }
            assertThat(created).isEqualTo(1);
        }
    }

    @Test
    void nothingIsAcceptedWhenNoLiveCycleIsOpen() throws Exception {
        for (String closed : List.of("cycle_status = 'CLOSED'", "cycle_status = 'OPEN', is_test_cycle = true",
                "is_test_cycle = false, application_close_at = now() - interval '1 minute'")) {
            jdbc.update("UPDATE admitflow.admission_cycle SET " + closed + " WHERE admission_cycle_id = ?", cycle);
            submit(asha, form("ROLL-1", open, cse)).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.errors[0].code").value("APPLICATIONS_CLOSED"));
        }
    }

    @Test
    void aCycleWithoutRequiredDocumentsTakesNoApplications() throws Exception {
        jdbc.update("UPDATE admitflow.document_requirement_rule SET effective_status = 'INACTIVE' WHERE institution_id = ?", a);

        submit(asha, form("ROLL-1", open, cse)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("CYCLE_NOT_READY"));
    }

    @Test
    void onlyTheOwnerAndStaffOfTheSameInstitutionCanReadIt() throws Exception {
        String application = submitted(asha, form("ROLL-1", open, cse));
        data.staff(a, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        data.staff(b, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        String otherApplicant = data.applicant(codeA, "9000000002", "ravi@test.example", PASSWORD);
        String otherInstitution = data.applicant(codeB, "9000000001", "asha@test.example", PASSWORD);

        read(asha, application).andExpect(status().isOk());
        read(data.signIn(codeA, "clerk@test.example", PASSWORD), application).andExpect(status().isOk());

        JsonNode neverExisted = notFound(read(asha, APPLICATIONS + "/" + UUID.randomUUID()));
        assertThat(List.of(
                notFound(read(otherApplicant, application)),
                notFound(read(otherInstitution, application)),
                notFound(read(data.signIn(codeB, "clerk@test.example", PASSWORD), application)),
                notFound(read(asha, APPLICATIONS + "/not-a-uuid")))).containsOnly(neverExisted);
    }

    @Test
    void staffCannotSubmitAndStrangersCannotDoAnything() throws Exception {
        data.staff(a, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);

        submit(data.signIn(codeA, "clerk@test.example", PASSWORD), form("ROLL-1", open, cse))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.errors[0].code").value("FORBIDDEN_ROLE"));
        mvc.perform(get(APPLICATIONS + "/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({"cetPercentile,100.001", "cetPercentile,-1", "physicsPercentile,97.8412", "mathematicsPercentile,",
            "dateOfBirth,2999-01-01", "cetRollNumber,''"})
    void anInvalidFieldIs422PointingAtIt(String field, String value) throws Exception {
        ObjectNode body = form("ROLL-1", open, cse);
        ((ObjectNode) body.at("/data/attributes")).put(field, value);

        submit(asha, body).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].source.pointer").value("/data/attributes/" + field));
    }

    @Test
    void anUnsupportedIncludeIs400() throws Exception {
        read(asha, submitted(asha, form("ROLL-1", open, cse)) + "?include=allotment").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].source.parameter").value("include"));
    }

    @Test
    void personalDataNeverReachesTheLogs(CapturedOutput output) throws Exception {
        submitted(asha, form("ROLL-77001", open, cse));
        submit(asha, form("ROLL-77001", open, cse));
        ObjectNode invalid = form("ROLL-77001", open, cse);
        ((ObjectNode) invalid.at("/data/attributes")).put("cetPercentile", "977.841");
        submit(asha, invalid);

        assertThat(output.getAll()).doesNotContain("ROLL-77001", "2008-10-07", "97.841", "977.841");
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    private ObjectNode form(String cetRoll, UUID category, UUID... branches) {
        ObjectNode body = json.createObjectNode();
        ObjectNode resource = body.putObject("data").put("type", "applications");
        resource.putObject("attributes").put("dateOfBirth", "2008-10-07").put("cetRollNumber", cetRoll)
                .put("cetPercentile", 97.841).put("mathematicsPercentile", 98.1).put("physicsPercentile", 95.02);
        ObjectNode relationships = resource.putObject("relationships");
        relationships.putObject("category").putObject("data")
                .put("type", "admission-categories").put("id", category.toString());
        ArrayNode chosen = relationships.putObject("preferredBranches").putArray("data");
        for (UUID branch : branches) {
            chosen.addObject().put("type", "cycle-branches").put("id", branch.toString());
        }
        return body;
    }

    private ResultActions submit(String token, ObjectNode body) throws Exception {
        return mvc.perform(post(APPLICATIONS).header("Authorization", "Bearer " + token)
                .contentType(JsonApi.MEDIA).content(body.toString()));
    }

    /** Submits and returns the path of the new application. */
    private String submitted(String token, ObjectNode body) throws Exception {
        return submit(token, body).andExpect(status().isCreated()).andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");
    }

    private ResultActions read(String token, String path) throws Exception {
        return mvc.perform(get(path).header("Authorization", "Bearer " + token));
    }

    private List<String> documentsOf(String token, String application) throws Exception {
        JsonNode included = json.readTree(read(token, application + "?include=documents")
                .andReturn().getResponse().getContentAsString()).path("included");
        assertThat(included.findValuesAsText("currentStatus")).containsOnly("MISSING");
        return included.findValuesAsText("documentCode");
    }

    private JsonNode notFound(ResultActions result) throws Exception {
        ObjectNode error = (ObjectNode) json.readTree(result.andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString()).at("/errors/0");
        error.remove("id");   // request ID differs; everything else must be identical
        return error;
    }
}
