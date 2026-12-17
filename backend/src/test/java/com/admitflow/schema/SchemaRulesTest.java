package com.admitflow.schema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs all Flyway migrations on a real PostgreSQL and checks the rules the database itself must enforce,
 * whatever the Java code does. Each test runs in a transaction that is rolled back. All data is invented.
 */
@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class SchemaRulesTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    JdbcTemplate jdbc;

    // One invented institution with a cycle, a branch, an applicant and an application, built fresh for each test.
    UUID vie;
    UUID cycle;
    UUID cse;
    UUID applicant;
    UUID application;
    UUID verifier;

    @BeforeEach
    void setUp() {
        vie = insert("INSERT INTO admitflow.institution (institution_code, legal_name, display_name)"
                + " VALUES ('TEST-A', 'Test Institute A', 'Test A') RETURNING institution_id");
        cycle = cycle(vie, "2027");
        cse = cycleBranch(vie, cycle, "CSE");
        UUID open = insert("INSERT INTO admitflow.admission_category (institution_id, category_code, display_name, category_class)"
                + " VALUES (?, 'OPEN', 'Open', 'OPEN') RETURNING category_id", vie);
        applicant = insert("INSERT INTO admitflow.applicant (institution_id, full_name, mobile_number)"
                + " VALUES (?, 'Asha Testcase', '9000000001') RETURNING applicant_id", vie);
        application = insert("INSERT INTO admitflow.application (institution_id, admission_cycle_id, applicant_id,"
                + " application_number, category_id) VALUES (?, ?, ?, 'T-0001', ?) RETURNING application_id",
                vie, cycle, applicant, open);
        verifier = insert("INSERT INTO admitflow.staff_account (institution_id, full_name, login_identifier,"
                + " login_identifier_normalized, password_hash) VALUES (?, 'Test Verifier', 'v1', 'v1', '{bcrypt}x')"
                + " RETURNING staff_account_id", vie);
    }

    @Test
    void migrationsCreateTheSchemaWithBrdAllotmentOrderByDefault() {
        String order = jdbc.queryForObject(
                "SELECT seat_pool_order FROM admitflow.admission_cycle WHERE admission_cycle_id = ?", String.class, cycle);
        assertThat(order).isEqualTo("OPEN_FIRST");   // open assumption A-1 (D-013, D-017)
    }

    @Test
    void aRecordCannotPointIntoAnotherInstitution() {
        UUID other = insert("INSERT INTO admitflow.institution (institution_code, legal_name, display_name)"
                + " VALUES ('TEST-B', 'Test Institute B', 'Test B') RETURNING institution_id");
        UUID otherCycle = cycle(other, "2027");
        UUID vieBranch = jdbc.queryForObject(
                "SELECT branch_id FROM admitflow.cycle_branch WHERE cycle_branch_id = ?", UUID.class, cse);

        // institution B's cycle offering institution A's branch
        assertThatThrownBy(() -> jdbc.update("INSERT INTO admitflow.cycle_branch"
                + " (institution_id, admission_cycle_id, branch_id, approved_intake) VALUES (?, ?, ?, 60)",
                other, otherCycle, vieBranch))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_cycle_branch_branch");
    }

    @Test
    void preferencesAreOneToFive() {
        assertThatThrownBy(() -> preference(application, cse, 6))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_branch_preference_order");
    }

    @Test
    void aPreferenceMustBeABranchOfTheApplicationsOwnCycle() {
        UUID otherCycleBranch = cycleBranch(vie, cycle(vie, "2028"), "IT");

        assertThatThrownBy(() -> preference(application, otherCycleBranch, 1))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_branch_preference_cycle_branch");
    }

    @Test
    void uploadsAboveTwoMegabytesAreRefused() {
        UUID slot = documentSlot();

        assertThatThrownBy(() -> upload(slot, 2 * 1024 * 1024 + 1))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_document_submission_size");
    }

    @Test
    void aRejectionNeedsAReason() {
        UUID submission = upload(documentSlot(), 1000);

        assertThatThrownBy(() -> jdbc.update("INSERT INTO admitflow.document_review (institution_id,"
                + " document_submission_id, reviewer_staff_account_id, decision, rejection_reason)"
                + " VALUES (?, ?, ?, 'REJECTED', '  ')", vie, submission, verifier))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ck_document_review_rejection_reason");
    }

    @Test
    void aReviewCanNeverBeChanged() {
        UUID submission = upload(documentSlot(), 1000);
        jdbc.update("INSERT INTO admitflow.document_review (institution_id, document_submission_id,"
                + " reviewer_staff_account_id, decision) VALUES (?, ?, ?, 'VERIFIED')", vie, submission, verifier);

        assertThatThrownBy(() -> jdbc.update("UPDATE admitflow.document_review SET decision = 'REJECTED',"
                + " rejection_reason = 'changed my mind'"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("append-only");
    }

    @Test
    void anUploadCanNeverBeDeleted() {
        UUID submission = upload(documentSlot(), 1000);

        assertThatThrownBy(() -> jdbc.update(
                "DELETE FROM admitflow.document_submission WHERE document_submission_id = ?", submission))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("append-only");
    }

    // --- invented fixtures ---------------------------------------------------------------------------------------

    private UUID insert(String sql, Object... args) {
        return jdbc.queryForObject(sql, UUID.class, args);
    }

    private UUID cycle(UUID institution, String label) {
        return insert("INSERT INTO admitflow.admission_cycle (institution_id, cycle_label) VALUES (?, ?)"
                + " RETURNING admission_cycle_id", institution, label);
    }

    private UUID cycleBranch(UUID institution, UUID cycleId, String code) {
        UUID branch = insert("INSERT INTO admitflow.branch (institution_id, branch_code, branch_name)"
                + " VALUES (?, ?, ?) ON CONFLICT (institution_id, branch_code)"
                + " DO UPDATE SET branch_name = EXCLUDED.branch_name RETURNING branch_id", institution, code, code);
        return insert("INSERT INTO admitflow.cycle_branch (institution_id, admission_cycle_id, branch_id, approved_intake)"
                + " VALUES (?, ?, ?, 60) RETURNING cycle_branch_id", institution, cycleId, branch);
    }

    private void preference(UUID applicationId, UUID cycleBranchId, int order) {
        jdbc.update("INSERT INTO admitflow.branch_preference (institution_id, admission_cycle_id, application_id,"
                + " cycle_branch_id, preference_order) VALUES (?, ?, ?, ?, ?)",
                vie, cycle, applicationId, cycleBranchId, order);
    }

    private UUID documentSlot() {
        UUID type = insert("INSERT INTO admitflow.document_type (institution_id, document_code, document_name)"
                + " VALUES (?, 'CET_SCORE_CARD', 'CET score card') RETURNING document_type_id", vie);
        return insert("INSERT INTO admitflow.application_document (institution_id, application_id, document_type_id)"
                + " VALUES (?, ?, ?) RETURNING application_document_id", vie, application, type);
    }

    private UUID upload(UUID slot, long sizeBytes) {
        return insert("INSERT INTO admitflow.document_submission (institution_id, application_document_id,"
                + " version_number, file_reference, media_type, size_bytes, sha256_checksum, uploaded_by_applicant_id)"
                + " VALUES (?, ?, 1, 'test/ref', 'application/pdf', ?, repeat('a', 64), ?)"
                + " RETURNING document_submission_id", vie, slot, sizeBytes, applicant);
    }
}
