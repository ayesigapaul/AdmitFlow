package com.admitflow.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/** A staff member who signs in (table {@code staff_account}, V2). Roles are separate rows, see {@link StaffRoleAssignment}. */
@Entity
public class StaffAccount {

    @Id
    @Column(name = "staff_account_id")
    private UUID id;

    private UUID institutionId;
    private String fullName;
    private String loginIdentifier;
    private String loginIdentifierNormalized;
    private String passwordHash;
    private String accountStatus;
    private Instant lastLoginAt;
    private Instant createdAt;
    private Instant updatedAt;

    protected StaffAccount() {
    }

    /** {@code passwordHash} must already be hashed by the PasswordEncoder; plain passwords never get here. */
    public StaffAccount(UUID institutionId, String fullName, String loginIdentifier, String passwordHash) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.fullName = fullName;
        this.loginIdentifier = loginIdentifier;
        this.loginIdentifierNormalized = normalizeLogin(loginIdentifier);
        this.passwordHash = passwordHash;
        this.accountStatus = "ACTIVE";
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /** Logins are matched ignoring case and surrounding spaces. */
    public static String normalizeLogin(String login) {
        return login.trim().toLowerCase(Locale.ROOT);
    }

    public boolean isActive() {
        return "ACTIVE".equals(accountStatus);
    }

    void recordLogin(Instant at) {
        this.lastLoginAt = at;
    }

    public UUID getId() {
        return id;
    }

    public UUID getInstitutionId() {
        return institutionId;
    }

    public String getFullName() {
        return fullName;
    }

    String getPasswordHash() {
        return passwordHash;
    }
}
