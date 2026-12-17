package com.admitflow.cycle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** A seat category, e.g. OPEN or NT-B (table {@code admission_category}, V3). */
@Entity
public class AdmissionCategory {

    @Id
    @Column(name = "category_id")
    private UUID id;

    private UUID institutionId;
    private String categoryCode;
    private String displayName;
    private boolean activeStatus;

    protected AdmissionCategory() {
    }

    public UUID getId() {
        return id;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isActiveStatus() {
        return activeStatus;
    }
}
