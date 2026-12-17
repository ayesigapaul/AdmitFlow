package com.admitflow.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;

/** A tenant: one college using the platform (table {@code institution}, V2). */
@Entity
public class Institution {

    @Id
    @Column(name = "institution_id")
    private UUID id;

    @Column(name = "institution_code")
    private String code;

    private String legalName;
    private String displayName;
    private String status;
    private Instant createdAt;

    protected Institution() {
    }

    public Institution(String code, String legalName, String displayName) {
        this.id = UUID.randomUUID();
        this.code = code;
        this.legalName = legalName;
        this.displayName = displayName;
        this.status = "ACTIVE";
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getDisplayName() {
        return displayName;
    }
}
