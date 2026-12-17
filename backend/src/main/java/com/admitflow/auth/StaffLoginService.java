package com.admitflow.auth;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.auth.StaffTokens.StaffSession;
import java.time.Instant;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Staff sign-in (BRD A.3 {@code POST /api/v1/auth/login}). */
@Service
public class StaffLoginService {

    private final StaffAccountRepository staffAccounts;
    private final Passwords passwords;
    private final StaffTokens tokens;

    StaffLoginService(StaffAccountRepository staffAccounts, Passwords passwords, StaffTokens tokens) {
        this.staffAccounts = staffAccounts;
        this.passwords = passwords;
        this.tokens = tokens;
    }

    /**
     * Unknown institution, unknown login, wrong password and a locked or disabled account all fail the same way,
     * so the answer never reveals which accounts exist.
     */
    @Transactional
    public StaffSession login(String institutionCode, String login, String password) {
        Optional<StaffAccount> account =
                staffAccounts.findForLogin(institutionCode.trim(), StaffAccount.normalizeLogin(login));
        boolean passwordMatches = passwords.matches(password, account.map(StaffAccount::getPasswordHash));
        if (account.isEmpty() || !passwordMatches || !account.get().isActive()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Sign-in failed",
                    "The institution code, login or password is not correct.");
        }
        StaffAccount staff = account.get();
        staff.recordLogin(Instant.now());
        return tokens.issue(staff, staffAccounts.findActiveRoles(staff.getInstitutionId(), staff.getId()));
    }
}
