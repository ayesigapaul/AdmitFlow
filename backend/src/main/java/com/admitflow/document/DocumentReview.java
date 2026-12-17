package com.admitflow.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** One verifier decision on one exact upload. Append-only (table {@code document_review}, V4). */
@Entity
public class DocumentReview {

    @Id
    @Column(name = "document_review_id")
    private UUID id;

    private UUID institutionId;
    private UUID documentSubmissionId;
    private UUID reviewerStaffAccountId;
    private String decision;
    private String rejectionReason;
    private Instant reviewedAt;

    protected DocumentReview() {
    }

    DocumentReview(UUID institutionId, UUID documentSubmissionId, UUID reviewer, String decision, String rejectionReason) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.documentSubmissionId = documentSubmissionId;
        this.reviewerStaffAccountId = reviewer;
        this.decision = decision;
        this.rejectionReason = rejectionReason;
        this.reviewedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getDecision() {
        return decision;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }
}
