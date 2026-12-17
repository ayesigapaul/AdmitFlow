package com.admitflow.testsupport;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.auth.StaffRole;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Invented test data for integration tests: institutions, staff and their sign-in tokens.
 * Never put real people or the client's file here (BRD A.4).
 */
public class TestData {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final MockMvc mvc;
    private final ObjectMapper json;

    public TestData(JdbcTemplate jdbc, PasswordEncoder passwordEncoder, MockMvc mvc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.mvc = mvc;
        this.json = json;
    }

    /** A random password for one test run, so there are no password literals in the code. */
    public static String randomPassword() {
        return "pw-" + UUID.randomUUID();
    }

    public UUID institution(String code) {
        return jdbc.queryForObject("INSERT INTO admitflow.institution (institution_code, legal_name, display_name)"
                + " VALUES (?, ?, ?) RETURNING institution_id", UUID.class, code, code + " Institute", code);
    }

    /** A staff account with one role. Returns the staff account id. */
    public UUID staff(UUID institution, String login, String password, String status, StaffRole role) {
        UUID id = jdbc.queryForObject("INSERT INTO admitflow.staff_account (institution_id, full_name, login_identifier,"
                + " login_identifier_normalized, password_hash, account_status) VALUES (?, ?, ?, ?, ?, ?)"
                + " RETURNING staff_account_id", UUID.class,
                institution, "Test " + role, login, login, passwordEncoder.encode(password), status);
        jdbc.update("INSERT INTO admitflow.staff_role_assignment (institution_id, staff_account_id, role_code)"
                + " VALUES (?, ?, ?)", institution, id, role.name());
        return id;
    }

    /** Signs in through the real login endpoint and returns the access token. */
    public String signIn(String institutionCode, String login, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/login").contentType(JsonApi.MEDIA)
                        .content(loginBody(institutionCode, login, password).toString()))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/attributes/accessToken").asText();
    }

    /** Registers an invented applicant, signs in, and returns the access token. */
    public String applicant(String institutionCode, String mobile, String email, String password) throws Exception {
        ObjectNode register = json.createObjectNode();
        register.putObject("data").put("type", "applicants").putObject("attributes")
                .put("institutionCode", institutionCode).put("fullName", "Asha Testcase").put("mobileNumber", mobile)
                .put("email", email).put("password", password);
        mvc.perform(post("/api/v1/applicants").contentType(JsonApi.MEDIA).content(register.toString()));
        String body = mvc.perform(post("/api/v1/auth/applicant-login").contentType(JsonApi.MEDIA)
                        .content(loginBody(institutionCode, email, password).toString()))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).at("/data/attributes/accessToken").asText();
    }

    public UUID openCycle(UUID institution) {
        return jdbc.queryForObject("INSERT INTO admitflow.admission_cycle (institution_id, cycle_label, cycle_status)"
                + " VALUES (?, '2027', 'OPEN') RETURNING admission_cycle_id", UUID.class, institution);
    }

    /** A branch offered in the cycle. Returns the cycle branch id. */
    public UUID cycleBranch(UUID institution, UUID cycle, String code) {
        UUID branch = jdbc.queryForObject("INSERT INTO admitflow.branch (institution_id, branch_code, branch_name)"
                + " VALUES (?, ?, ?) RETURNING branch_id", UUID.class, institution, code, code + " branch");
        return jdbc.queryForObject("INSERT INTO admitflow.cycle_branch (institution_id, admission_cycle_id, branch_id,"
                + " approved_intake) VALUES (?, ?, ?, 60) RETURNING cycle_branch_id", UUID.class, institution, cycle, branch);
    }

    public UUID category(UUID institution, String code, String categoryClass) {
        return jdbc.queryForObject("INSERT INTO admitflow.admission_category (institution_id, category_code,"
                + " display_name, category_class) VALUES (?, ?, ?, ?) RETURNING category_id", UUID.class,
                institution, code, code, categoryClass);
    }

    public UUID documentType(UUID institution, String code) {
        return jdbc.queryForObject("INSERT INTO admitflow.document_type (institution_id, document_code, document_name)"
                + " VALUES (?, ?, ?) RETURNING document_type_id", UUID.class, institution, code, code);
    }

    /** {@code category} null = asked from every applicant. */
    public void documentRule(UUID institution, UUID cycle, UUID category, UUID documentType) {
        jdbc.update("INSERT INTO admitflow.document_requirement_rule (institution_id, admission_cycle_id, category_id,"
                + " document_type_id) VALUES (?, ?, ?, ?)", institution, cycle, category, documentType);
    }

    /** Submits a valid application with one branch. Returns its path, e.g. /api/v1/applications/{id}. */
    public String submitApplication(String applicantToken, UUID category, UUID cycleBranch) throws Exception {
        ObjectNode body = json.createObjectNode();
        ObjectNode resource = body.putObject("data").put("type", "applications");
        resource.putObject("attributes").put("dateOfBirth", "2008-10-07").put("cetRollNumber", "ROLL-" + UUID.randomUUID())
                .put("cetPercentile", 97.841).put("mathematicsPercentile", 98.1).put("physicsPercentile", 95.02);
        ObjectNode relationships = resource.putObject("relationships");
        relationships.putObject("category").putObject("data").put("type", "admission-categories").put("id", category.toString());
        relationships.putObject("preferredBranches").putArray("data").addObject()
                .put("type", "cycle-branches").put("id", cycleBranch.toString());
        return mvc.perform(post("/api/v1/applications").header("Authorization", "Bearer " + applicantToken)
                        .contentType(JsonApi.MEDIA).content(body.toString()))
                .andReturn().getResponse().getHeader("Location");
    }

    public ObjectNode loginBody(String institutionCode, String login, String password) {
        ObjectNode body = json.createObjectNode();
        body.putObject("data").put("type", "sessions").putObject("attributes")
                .put("institutionCode", institutionCode).put("loginIdentifier", login).put("password", password);
        return body;
    }
}
