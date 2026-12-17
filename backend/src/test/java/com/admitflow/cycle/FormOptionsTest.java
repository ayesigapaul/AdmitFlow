package com.admitflow.cycle;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.admitflow.testsupport.TestData;
import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/** The form lists only the signed-in user's institution's active branches (open cycle) and categories. */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class FormOptionsTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    static final String PASSWORD = TestData.randomPassword();

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired ObjectMapper json;

    TestData data;
    UUID a;
    UUID cycle;
    String asha;

    @BeforeEach
    void seed() throws Exception {
        data = new TestData(jdbc, passwordEncoder, mvc, json);
        a = data.institution("TEST-A");
        cycle = data.openCycle(a);
        data.cycleBranch(a, cycle, "IT");
        data.cycleBranch(a, cycle, "CSE");
        data.category(a, "OPEN", "OPEN");
        UUID b = data.institution("TEST-B");
        data.cycleBranch(b, data.openCycle(b), "MECH");
        data.category(b, "SC", "RESERVED");
        asha = data.applicant("TEST-A", "9000000001", "asha@test.example", PASSWORD);
    }

    @Test
    void branchesOfTheOpenCycleOfThisInstitutionOnly() throws Exception {
        UUID closed = jdbc.queryForObject("INSERT INTO admitflow.admission_cycle (institution_id, cycle_label,"
                + " cycle_status) VALUES (?, '2026', 'CLOSED') RETURNING admission_cycle_id", UUID.class, a);
        data.cycleBranch(a, closed, "OLD");
        jdbc.update("UPDATE admitflow.branch SET active_status = false WHERE branch_code = 'IT'");
        data.cycleBranch(a, cycle, "ENTC");

        assertThat(list("/api/v1/cycle-branches", "branchCode")).containsExactly("CSE", "ENTC");
    }

    @Test
    void noOpenCycleMeansAnEmptyList() throws Exception {
        jdbc.update("UPDATE admitflow.admission_cycle SET cycle_status = 'CLOSED' WHERE admission_cycle_id = ?", cycle);

        mvc.perform(get("/api/v1/cycle-branches").header("Authorization", "Bearer " + asha))
                .andExpect(status().isOk()).andExpect(content().json("{\"data\": []}", JsonCompareMode.STRICT));
    }

    @Test
    void categoriesOfThisInstitutionOnly() throws Exception {
        assertThat(list("/api/v1/admission-categories", "code")).containsExactly("OPEN");
    }

    private List<String> list(String path, String attribute) throws Exception {
        String body = mvc.perform(get(path).header("Authorization", "Bearer " + asha)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("data").findValuesAsText(attribute);
    }

    @Test
    void signInIsNeeded() throws Exception {
        mvc.perform(get("/api/v1/cycle-branches")).andExpect(status().isUnauthorized());
    }
}
