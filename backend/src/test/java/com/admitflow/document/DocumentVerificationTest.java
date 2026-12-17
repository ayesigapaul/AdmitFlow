package com.admitflow.document;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.auth.StaffRole;
import com.admitflow.testsupport.TestData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * P6 (#21): one test per rule for verifying or rejecting a document (BRD R6, R7, AC-1). Invented people only.
 * Not @Transactional: each request commits, as in production; each test uses its own new institutions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class DocumentVerificationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    static final String PASSWORD = TestData.randomPassword();

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;

    TestData data;
    String codeA = "A-" + UUID.randomUUID().toString().substring(0, 8);
    String codeB = "B-" + UUID.randomUUID().toString().substring(0, 8);
    UUID a;
    String asha;
    String verifier;
    String application;
    UUID card;
    UUID marksheet;

    @BeforeEach
    void seed() throws Exception {
        data = new TestData(jdbc, passwordEncoder, mvc, json);
        a = data.institution(codeA);
        UUID cycle = data.openCycle(a);
        UUID open = data.category(a, "OPEN", "OPEN");
        UUID cse = data.cycleBranch(a, cycle, "CSE");
        data.documentRule(a, cycle, null, data.documentType(a, "CET_SCORE_CARD"));
        data.documentRule(a, cycle, null, data.documentType(a, "HSC_MARKSHEET"));
        asha = data.applicant(codeA, "9000000001", "asha@test.example", PASSWORD);
        data.staff(a, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        verifier = data.signIn(codeA, "clerk@test.example", PASSWORD);

        application = data.submitApplication(asha, open, cse);
        card = slot("CET_SCORE_CARD");
        marksheet = slot("HSC_MARKSHEET");
    }

    @Test
    void verifyingEveryRequiredDocumentVerifiesTheApplication() throws Exception {
        upload(card);
        upload(marksheet);

        review(verifier, card, "VERIFIED", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.type").value("document-reviews"))
                .andExpect(jsonPath("$.included[0].attributes.currentStatus").value("VERIFIED"));
        assertThat(applicationStatus()).isEqualTo("UNDER_REVIEW");

        review(verifier, marksheet, "VERIFIED", null).andExpect(status().isCreated());
        assertThat(applicationStatus()).isEqualTo("VERIFIED");
    }

    @Test
    void aRejectionNeedsAReasonAndTheApplicantSeesIt() throws Exception {
        upload(card);
        review(verifier, card, "REJECTED", "  ").andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0].source.pointer").value("/data/attributes/rejectionReason"));

        review(verifier, card, "REJECTED", "Score card is not legible; please upload again.")
                .andExpect(status().isCreated());

        JsonNode slot = documents(asha).stream().filter(d -> d.path("documentCode").asText().equals("CET_SCORE_CARD"))
                .findFirst().orElseThrow();
        assertThat(slot.path("currentStatus").asText()).isEqualTo("REJECTED");
        assertThat(slot.path("rejectionReason").asText()).isEqualTo("Score card is not legible; please upload again.");
    }

    @Test
    void aLaterRejectionTakesTheApplicationBackFromVerified() throws Exception {
        upload(card);
        upload(marksheet);
        review(verifier, card, "VERIFIED", null);
        review(verifier, marksheet, "VERIFIED", null);

        review(verifier, marksheet, "REJECTED", "Wrong year.").andExpect(status().isCreated());
        assertThat(applicationStatus()).isEqualTo("UNDER_REVIEW");
    }

    @Test
    void theLatestUploadIsReviewedAndEveryReviewIsKept() throws Exception {
        upload(card);
        review(verifier, card, "REJECTED", "Blurred.");
        UUID second = upload(card);

        review(verifier, card, "VERIFIED", null).andExpect(status().isCreated());
        assertThat(jdbc.queryForList("SELECT document_submission_id FROM admitflow.document_review"
                + " WHERE institution_id = ? ORDER BY reviewed_at, decision", UUID.class, a)).hasSize(2).last().isEqualTo(second);
        assertThat(documents(asha).stream().map(d -> d.path("rejectionReason").isNull())).containsOnly(true);
    }

    @Test
    void nothingUploadedIs409() throws Exception {
        review(verifier, card, "VERIFIED", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("NO_SUBMISSION_TO_REVIEW"));
    }

    @Test
    void onlyVerifiersMayReview() throws Exception {
        upload(card);
        data.staff(a, "head@test.example", PASSWORD, "ACTIVE", StaffRole.ADMINISTRATOR);

        for (String token : List.of(data.signIn(codeA, "head@test.example", PASSWORD), asha)) {
            review(token, card, "VERIFIED", null).andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.errors[0].code").value("FORBIDDEN_ROLE"));
        }
    }

    @Test
    void anotherInstitutionsVerifierGetsTheSame404AsForNothing() throws Exception {
        upload(card);
        UUID b = data.institution(codeB);
        data.staff(b, "clerk@test.example", PASSWORD, "ACTIVE", StaffRole.VERIFIER);
        String otherVerifier = data.signIn(codeB, "clerk@test.example", PASSWORD);

        JsonNode neverExisted = notFound(review(verifier, UUID.randomUUID(), "VERIFIED", null));
        assertThat(List.of(
                notFound(review(otherVerifier, card, "VERIFIED", null)),
                notFound(review(verifier, "/api/v1/applications/" + UUID.randomUUID(), card)))).containsOnly(neverExisted);
        assertThat(slotStatus(card)).isEqualTo("PENDING");
    }

    @Test
    void aCancelledApplicationIsNotReviewed() throws Exception {
        upload(card);
        jdbc.update("UPDATE admitflow.application SET application_status = 'CANCELLED', cancelled_at = now(),"
                + " cancellation_reason = 'Withdrawn by applicant' WHERE institution_id = ?", a);

        review(verifier, card, "VERIFIED", null).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].code").value("APPLICATION_CANCELLED"));
    }

    // --- helpers -------------------------------------------------------------------------------------------------

    /** Stands in for the upload endpoint (T4): a new version, slot back to PENDING. Returns the submission id. */
    private UUID upload(UUID slot) {
        UUID id = jdbc.queryForObject("INSERT INTO admitflow.document_submission (institution_id, application_document_id,"
                + " version_number, file_reference, media_type, size_bytes, sha256_checksum, uploaded_by_applicant_id)"
                + " SELECT ?, ?, coalesce(max(version_number), 0) + 1, 'test/' || gen_random_uuid(), 'application/pdf', 1000,"
                + " repeat('a', 64), (SELECT applicant_id FROM admitflow.applicant WHERE institution_id = ?)"
                + " FROM admitflow.document_submission WHERE application_document_id = ?"
                + " RETURNING document_submission_id", UUID.class, a, slot, a, slot);
        jdbc.update("UPDATE admitflow.application_document SET current_status = 'PENDING' WHERE application_document_id = ?", slot);
        return id;
    }

    private ObjectNode body(String decision, String reason) {
        ObjectNode body = json.createObjectNode();
        ObjectNode attributes = body.putObject("data").put("type", "document-reviews").putObject("attributes")
                .put("decision", decision);
        if (reason != null) {
            attributes.put("rejectionReason", reason);
        }
        return body;
    }

    private ResultActions review(String token, UUID slot, String decision, String reason) throws Exception {
        return mvc.perform(post(application + "/documents/" + slot + "/verify").header("Authorization", "Bearer " + token)
                .contentType(JsonApi.MEDIA).content(body(decision, reason).toString()));
    }

    /** The right document, but asked for under another application. */
    private ResultActions review(String token, String otherApplication, UUID slot) throws Exception {
        return mvc.perform(post(otherApplication + "/documents/" + slot + "/verify").header("Authorization", "Bearer " + token)
                .contentType(JsonApi.MEDIA).content(body("VERIFIED", null).toString()));
    }

    private List<JsonNode> documents(String token) throws Exception {
        String body = mvc.perform(get(application + "?include=documents").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("included").findValues("attributes");
    }

    private UUID slot(String code) {
        return jdbc.queryForObject("SELECT d.application_document_id FROM admitflow.application_document d"
                + " JOIN admitflow.document_type t ON t.document_type_id = d.document_type_id"
                + " WHERE d.institution_id = ? AND t.document_code = ?", UUID.class, a, code);
    }

    private String slotStatus(UUID slot) {
        return jdbc.queryForObject("SELECT current_status FROM admitflow.application_document"
                + " WHERE application_document_id = ?", String.class, slot);
    }

    private String applicationStatus() {
        return jdbc.queryForObject("SELECT application_status FROM admitflow.application WHERE institution_id = ?",
                String.class, a);
    }

    private JsonNode notFound(ResultActions result) throws Exception {
        ObjectNode error = (ObjectNode) json.readTree(result.andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString()).at("/errors/0");
        error.remove("id");
        return error;
    }
}
