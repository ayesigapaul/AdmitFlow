package com.admitflow.applicant;

import com.admitflow.tenant.TenantRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface ApplicantRepository extends TenantRepository<Applicant> {

    /** {@code login} is a normalized mobile number or email. People without a password (imported rows) can't sign in. */
    @Query("""
            select a from Applicant a
            where a.institutionId = :institutionId
              and a.passwordHash is not null
              and (a.mobileNormalized = :login or a.emailNormalized = :login)""")
    Optional<Applicant> findForLogin(UUID institutionId, String login);

    /**
     * Makes registrations of one institution wait for each other until commit, so two requests at the same moment
     * can't both pass the duplicate check. Replace with a unique index once its scope is confirmed (DB-13/14, Q21).
     */
    @Query(nativeQuery = true, value = """
            select 1 from pg_advisory_xact_lock(hashtextextended(cast(:institutionId as text), 0))""")
    Integer lockRegistrations(UUID institutionId);
}
