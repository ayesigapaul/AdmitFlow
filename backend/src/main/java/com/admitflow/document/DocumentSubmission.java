package com.admitflow.document;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** One uploaded version of a document. Append-only: never changed or deleted (table {@code document_submission}, V4). */
@Entity
public class DocumentSubmission {

    @Id
    @Column(name = "document_submission_id")
    private UUID id;

    private UUID institutionId;
    private UUID applicationDocumentId;
    private int versionNumber;

    protected DocumentSubmission() {
    }

    public UUID getId() {
        return id;
    }
}
