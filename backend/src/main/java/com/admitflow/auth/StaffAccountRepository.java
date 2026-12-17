package com.admitflow.auth;

import com.admitflow.tenant.CrossTenant;
import com.admitflow.tenant.TenantRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface StaffAccountRepository extends TenantRepository<StaffAccount> {

    /** The account for this login in this (active) institution. Logins are only unique within one institution. */
    @CrossTenant(reason = "sign-in runs before anyone is signed in; the institution code comes from the login form")
    @Query("""
            select s from StaffAccount s, com.admitflow.tenant.Institution i
            where i.id = s.institutionId
              and upper(i.code) = upper(:institutionCode)
              and i.status = 'ACTIVE'
              and s.loginIdentifierNormalized = :normalizedLogin""")
    Optional<StaffAccount> findForLogin(String institutionCode, String normalizedLogin);

    @Query("""
            select r.role from StaffRoleAssignment r
            where r.institutionId = :institutionId and r.staffAccountId = :staffAccountId and r.active = true
            order by r.role""")
    List<StaffRole> findActiveRoles(UUID institutionId, UUID staffAccountId);
}
