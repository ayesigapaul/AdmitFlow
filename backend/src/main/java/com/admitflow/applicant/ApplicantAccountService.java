package com.admitflow.applicant;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.auth.Passwords;
import com.admitflow.auth.StaffTokens;
import com.admitflow.auth.StaffTokens.AccessToken;
import com.admitflow.tenant.CurrentTenant;
import com.admitflow.tenant.Institution;
import com.admitflow.tenant.InstitutionRepository;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applicant registration and sign-in with mobile number or email plus a password. This is the team's proposal
 * (design R6, D-022) until the client answers Q20; another method only has to end in the same token.
 */
@Service
public class ApplicantAccountService {

    private final InstitutionRepository institutions;
    private final ApplicantRepository applicants;
    private final PasswordEncoder passwordEncoder;
    private final Passwords passwords;
    private final StaffTokens tokens;

    ApplicantAccountService(InstitutionRepository institutions, ApplicantRepository applicants,
                            PasswordEncoder passwordEncoder, Passwords passwords, StaffTokens tokens) {
        this.institutions = institutions;
        this.applicants = applicants;
        this.passwordEncoder = passwordEncoder;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    @Transactional
    public Applicant register(String institutionCode, String fullName, String mobile, String email, String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {   // BCrypt's limit is bytes, not characters
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_FAILED", "Invalid attribute",
                    "The password is too long.");
        }
        UUID institutionId = CurrentTenant.require(institutions.findActiveByCode(institutionCode)).getId();
        Applicant applicant = new Applicant(institutionId, fullName.trim(), mobile.trim(), email.trim(),
                passwordEncoder.encode(password));

        applicants.lockRegistrations(institutionId);
        if (applicants.findForLogin(institutionId, Applicant.normalizeLogin(mobile)).isPresent()
                || applicants.findForLogin(institutionId, Applicant.normalizeLogin(email)).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_APPLICANT", "Already registered",
                    "An account with this mobile number or email already exists. Sign in instead.");
        }
        return applicants.save(applicant);
    }

    /** Every failure is the same 401, so the answer never reveals which accounts exist. */
    @Transactional(readOnly = true)
    public Session login(String institutionCode, String login, String password) {
        Optional<Applicant> found = institutions.findActiveByCode(institutionCode).map(Institution::getId)
                .flatMap(id -> applicants.findForLogin(id, Applicant.normalizeLogin(login)));
        if (!passwords.matches(password, found.map(Applicant::getPasswordHash))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Sign-in failed",
                    "The institution code, mobile number or email, or password is not correct.");
        }
        Applicant applicant = found.orElseThrow();
        return new Session(applicant,
                tokens.sign("APPLICANT", applicant.getInstitutionId(), applicant.getId(), List.of("APPLICANT")));
    }

    public record Session(Applicant applicant, AccessToken token) {
    }
}
