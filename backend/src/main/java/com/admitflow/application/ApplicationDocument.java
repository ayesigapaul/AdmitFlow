package com.admitflow.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** A document slot on an application; uploads and reviews go under it (table {@code application_document}, V4). */
@Entity
public class ApplicationDocument {

    @Id
    @Column(name = "application_document_id")
    private UUID id;

    private UUID institutionId;
    private UUID applicationId;
    private UUID documentTypeId;
    private UUID sourceRuleId;
    private boolean requiredFlag;
    private String currentStatus;
    private Instant createdAt;
    private Instant updatedAt;

    protected ApplicationDocument() {
    }

    ApplicationDocument(UUID institutionId, UUID applicationId, UUID documentTypeId, UUID sourceRuleId, boolean required) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.applicationId = applicationId;
        this.documentTypeId = documentTypeId;
        this.sourceRuleId = sourceRuleId;
        this.requiredFlag = required;
        this.currentStatus = "MISSING";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }
}
