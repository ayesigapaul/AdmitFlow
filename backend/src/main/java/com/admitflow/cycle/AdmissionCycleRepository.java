package com.admitflow.cycle;

import com.admitflow.tenant.TenantRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface AdmissionCycleRepository extends TenantRepository<AdmissionCycle> {

    /** The cycle taking applications now. Never the test cycle that holds last year's file. */
    @Query("""
            select c from AdmissionCycle c
            where c.institutionId = :institutionId and c.cycleStatus = 'OPEN' and c.testCycle = false
              and (c.applicationOpenAt is null or c.applicationOpenAt <= instant)
              and (c.applicationCloseAt is null or c.applicationCloseAt > instant)""")
    Optional<AdmissionCycle> findOpen(UUID institutionId);

    /** How many of these branches are offered in this cycle. */
    @Query("""
            select count(cb) from CycleBranch cb, Branch b
            where cb.institutionId = :institutionId and cb.admissionCycleId = :cycleId and cb.id in :cycleBranchIds
              and cb.activeStatus = true and b.id = cb.branchId and b.activeStatus = true""")
    long countOffered(UUID institutionId, UUID cycleId, Collection<UUID> cycleBranchIds);

    @Query("""
            select r from DocumentRequirementRule r
            where r.institutionId = :institutionId and r.admissionCycleId = :cycleId and r.effectiveStatus = 'ACTIVE'
              and (r.categoryId is null or r.categoryId = :categoryId)
            order by r.categoryId nulls first, r.id""")
    List<DocumentRequirementRule> findDocumentRules(UUID institutionId, UUID cycleId, UUID categoryId);
}
