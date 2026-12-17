package com.admitflow.tenant;

import com.admitflow.api.jsonapi.NotFoundException;
import com.admitflow.auth.StaffTokens;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Who is asking, taken only from the signed-in token (BRD A.2, CLAUDE.md §6).
 * Never take an institution id from a request body, query parameter or header.
 *
 * <pre>
 * Branch branch = CurrentTenant.require(branches.findByInstitutionIdAndId(CurrentTenant.institutionId(), id));
 * </pre>
 */
public final class CurrentTenant {

    private CurrentTenant() {
    }

    /** The signed-in user's institution. Every token carries it (checked when the token is read, see TokenConfig). */
    public static UUID institutionId() {
        return UUID.fromString(token().getToken().getClaimAsString(StaffTokens.INSTITUTION));
    }

    /** The signed-in user's own id (staff account id for staff). */
    public static UUID userId() {
        return UUID.fromString(token().getToken().getSubject());
    }

    /** False for applicants, who may only see what is theirs. */
    public static boolean isStaff() {
        return "STAFF".equals(token().getToken().getClaimAsString(StaffTokens.KIND));
    }

    /** The record, or the standard 404 when it doesn't exist <b>or belongs to another institution</b> (AC-1). */
    public static <T> T require(Optional<T> found) {
        return found.orElseThrow(NotFoundException::new);
    }

    private static JwtAuthenticationToken token() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            return jwt;
        }
        // only reachable from code that runs without sign-in: a programming error, not a user error
        throw new IllegalStateException("No signed-in user: CurrentTenant used on a public path");
    }
}
