package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** One year of admissions (table {@code admission_cycle}, V3). */
@Entity
public class AdmissionCycle {

    @Id
    @Column(name = "admission_cycle_id")
    private UUID id;

    private UUID institutionId;
    private String cycleStatus;
    private Instant applicationOpenAt;
    private Instant applicationCloseAt;

    @Column(name = "is_test_cycle")
    private boolean testCycle;

    protected AdmissionCycle() {
    }

    public UUID getId() {
        return id;
    }
}
