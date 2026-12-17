package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Which document a cycle asks for (Rule 4). No category = every applicant (table {@code document_requirement_rule}, V3). */
@Entity
public class DocumentRequirementRule {

    @Id
    @Column(name = "rule_id")
    private UUID id;

    private UUID institutionId;
    private UUID admissionCycleId;
    private UUID categoryId;
    private UUID documentTypeId;
    private boolean requiredFlag;
    private String effectiveStatus;

    protected DocumentRequirementRule() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getDocumentTypeId() {
        return documentTypeId;
    }

    public boolean isRequiredFlag() {
        return requiredFlag;
    }
}
