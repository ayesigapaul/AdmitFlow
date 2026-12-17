package com.admitflow.application;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** One chosen branch; order 1 is the first choice (table {@code branch_preference}, V4). */
@Entity
public class BranchPreference {

    @Id
    @Column(name = "branch_preference_id")
    private UUID id;

    private UUID institutionId;
    private UUID admissionCycleId;
    private UUID applicationId;
    private UUID cycleBranchId;
    private short preferenceOrder;
    private Instant createdAt;

    protected BranchPreference() {
    }

    BranchPreference(UUID institutionId, UUID admissionCycleId, UUID applicationId, UUID cycleBranchId, int order) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.admissionCycleId = admissionCycleId;
        this.applicationId = applicationId;
        this.cycleBranchId = cycleBranchId;
        this.preferenceOrder = (short) order;
        this.createdAt = Instant.now();
    }
}
