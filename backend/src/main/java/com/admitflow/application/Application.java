package com.admitflow.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One applicant's entry for one cycle (table {@code application}, V4). Never deleted, only cancelled (Rule 6). */
@Entity
public class Application {

    @Id
    @Column(name = "application_id")
    private UUID id;

    private UUID institutionId;
    private UUID admissionCycleId;
    private UUID applicantId;
    private String applicationNumber;
    private String cetRollNumber;
    private UUID categoryId;
    private BigDecimal cetPercentile;
    private BigDecimal mathematicsPercentile;
    private BigDecimal physicsPercentile;
    private String applicationStatus;
    private String dataOrigin;
    private Instant submittedAt;
    private String cancellationReason;
    private Instant createdAt;
    private Instant updatedAt;

    protected Application() {
    }

    /** A submitted, live application. */
    Application(UUID institutionId, UUID admissionCycleId, UUID applicantId, String applicationNumber,
                String cetRollNumber, UUID categoryId, Scores scores) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.admissionCycleId = admissionCycleId;
        this.applicantId = applicantId;
        this.applicationNumber = applicationNumber;
        this.cetRollNumber = cetRollNumber;
        this.categoryId = categoryId;
        this.cetPercentile = scores.cet();
        this.mathematicsPercentile = scores.mathematics();
        this.physicsPercentile = scores.physics();
        this.applicationStatus = "SUBMITTED";
        this.dataOrigin = "LIVE";
        this.submittedAt = Instant.now();
        this.createdAt = this.submittedAt;
        this.updatedAt = this.submittedAt;
    }

    /** Exact decimals, never float: these decide the merit order. */
    record Scores(BigDecimal cet, BigDecimal mathematics, BigDecimal physics) {
    }

    public boolean isCancelled() {
        return "CANCELLED".equals(applicationStatus);
    }

    /** After a document decision: VERIFIED only when every required document is verified (R7, SRS-FR-018). */
    public void documentsChecked(boolean allRequiredVerified) {
        this.applicationStatus = allRequiredVerified ? "VERIFIED" : "UNDER_REVIEW";
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getApplicantId() {
        return applicantId;
    }

    public String getApplicationNumber() {
        return applicationNumber;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public BigDecimal getCetPercentile() {
        return cetPercentile;
    }

    public BigDecimal getMathematicsPercentile() {
        return mathematicsPercentile;
    }

    public BigDecimal getPhysicsPercentile() {
        return physicsPercentile;
    }

    public String getApplicationStatus() {
        return applicationStatus;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }
}
