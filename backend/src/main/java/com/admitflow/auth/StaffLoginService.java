package com.admitflow.auth;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.auth.StaffTokens.StaffSession;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff sign-in (BRD A.3 {@code POST /api/v1/auth/login}). */
@Service
public class StaffLoginService {

    private final StaffAccountRepository staffAccounts;
    private final PasswordEncoder passwordEncoder;
    private final StaffTokens tokens;
    // checked when the login doesn't exist, so a wrong login takes as long as a wrong password
    private final String hashOfNothing;

    StaffLoginService(StaffAccountRepository staffAccounts, PasswordEncoder passwordEncoder, StaffTokens tokens) {
        this.staffAccounts = staffAccounts;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.hashOfNothing = passwordEncoder.encode("no account has this password");
    }

    /**
     * Unknown institution, unknown login, wrong password and a locked or disabled account all fail the same way,
     * so the answer never reveals which accounts exist.
     */
    @Transactional
    public StaffSession login(String institutionCode, String login, String password) {
        Optional<StaffAccount> account =
                staffAccounts.findForLogin(institutionCode.trim(), StaffAccount.normalizeLogin(login));
        boolean passwordMatches = matches(password, account.map(StaffAccount::getPasswordHash).orElse(hashOfNothing));
        if (account.isEmpty() || !passwordMatches || !account.get().isActive()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Sign-in failed",
                    "The institution code, login or password is not correct.");
        }
        StaffAccount staff = account.get();
        staff.recordLogin(Instant.now());
        return tokens.issue(staff, staffAccounts.findActiveRoles(staff.getInstitutionId(), staff.getId()));
    }

    private boolean matches(String password, String hash) {
        try {
            return passwordEncoder.matches(password, hash);
        } catch (IllegalArgumentException tooLongForBcrypt) {   // BCrypt refuses passwords over 72 bytes
            return false;
        }
    }
}
