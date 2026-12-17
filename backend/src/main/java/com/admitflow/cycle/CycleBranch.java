package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** A branch offered in one cycle (table {@code cycle_branch}, V3). */
@Entity
public class CycleBranch {

    @Id
    @Column(name = "cycle_branch_id")
    private UUID id;

    private UUID institutionId;
    private UUID admissionCycleId;
    private UUID branchId;
    private boolean activeStatus;

    protected CycleBranch() {
    }

    public UUID getId() {
        return id;
    }
}
