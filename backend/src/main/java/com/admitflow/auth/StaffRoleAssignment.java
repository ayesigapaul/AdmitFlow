package com.admitflow.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** One role given to one staff member (table {@code staff_role_assignment}, V2). Revoking keeps the row as history. */
@Entity
public class StaffRoleAssignment {

    @Id
    @Column(name = "role_assignment_id")
    private UUID id;

    private UUID institutionId;
    private UUID staffAccountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_code")
    private StaffRole role;

    private boolean active;
    private UUID assignedByStaffAccountId;
    private Instant assignedAt;
    private Instant revokedAt;

    protected StaffRoleAssignment() {
    }

    public StaffRoleAssignment(StaffAccount staff, StaffRole role) {
        this.id = UUID.randomUUID();
        this.institutionId = staff.getInstitutionId();
        this.staffAccountId = staff.getId();
        this.role = role;
        this.active = true;
        this.assignedAt = Instant.now();
    }
}
