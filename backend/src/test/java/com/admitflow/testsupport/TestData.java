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

    public ObjectNode loginBody(String institutionCode, String login, String password) {
        ObjectNode body = json.createObjectNode();
        body.putObject("data").put("type", "sessions").putObject("attributes")
                .put("institutionCode", institutionCode).put("loginIdentifier", login).put("password", password);
        return body;
    }
}
