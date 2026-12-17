package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** A branch of study, e.g. CSE (table {@code branch}, V3). */
@Entity
public class Branch {

    @Id
    @Column(name = "branch_id")
    private UUID id;

    private UUID institutionId;
    private String branchCode;
    private String branchName;
    private boolean activeStatus;

    protected Branch() {
    }

    public UUID getId() {
        return id;
    }
}
