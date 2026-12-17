package com.admitflow.auth;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StaffAccountRepository extends JpaRepository<StaffAccount, UUID> {

    /** The account for this login in this (active) institution. Logins are only unique within one institution. */
    @Query("""
            select s from StaffAccount s, com.admitflow.tenant.Institution i
            where i.id = s.institutionId
              and upper(i.code) = upper(:institutionCode)
              and i.status = 'ACTIVE'
              and s.loginIdentifierNormalized = :normalizedLogin""")
    Optional<StaffAccount> findForLogin(String institutionCode, String normalizedLogin);

    @Query("""
            select r.role from StaffRoleAssignment r
            where r.staffAccountId = :staffAccountId and r.active = true
            order by r.role""")
    List<StaffRole> findActiveRoles(UUID staffAccountId);
}
