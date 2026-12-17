package com.admitflow.applicant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

/** A person who applies (table {@code applicant}, V4 and V5). Scores, category and preferences are on the application. */
@Entity
public class Applicant {

    @Id
    @Column(name = "applicant_id")
    private UUID id;

    private UUID institutionId;
    private String fullName;
    private String mobileNumber;
    private String mobileNormalized;
    private String emailAddress;
    private String emailNormalized;
    private String passwordHash;
    private LocalDate dateOfBirth;
    private Instant createdAt;
    private Instant updatedAt;

    protected Applicant() {
    }

    /** {@code passwordHash} must already be hashed by the PasswordEncoder; plain passwords never get here. */
    Applicant(UUID institutionId, String fullName, String mobileNumber, String emailAddress, String passwordHash) {
        this.id = UUID.randomUUID();
        this.institutionId = institutionId;
        this.fullName = fullName;
        this.mobileNumber = mobileNumber;
        this.mobileNormalized = normalizeLogin(mobileNumber);
        this.emailAddress = emailAddress;
        this.emailNormalized = normalizeLogin(emailAddress);
        this.passwordHash = passwordHash;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    /** Email: ignore case and outer spaces. Mobile: +91 and the last 10 digits, however it was typed. */
    static String normalizeLogin(String login) {
        if (login.contains("@")) {
            return login.trim().toLowerCase(Locale.ROOT);
        }
        String digits = login.replaceAll("[^0-9]", "");
        return "+91" + digits.substring(Math.max(0, digits.length() - 10));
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

    /** Given on the application form; decides ties between equal scores (Rule 3). */
    public void setDateOfBirth(LocalDate dateOfBirth) {
        this.dateOfBirth = dateOfBirth;
        this.updatedAt = Instant.now();
    }

    String getPasswordHash() {
        return passwordHash;
    }
}
