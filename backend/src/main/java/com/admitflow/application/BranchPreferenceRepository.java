package com.admitflow.application;

import com.admitflow.tenant.TenantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface BranchPreferenceRepository extends TenantRepository<BranchPreference> {

    /** First choice first. */
    @Query("""
            select new com.admitflow.application.BranchPreferenceRepository$ChosenBranch(cb.id, b.branchCode, b.branchName)
            from BranchPreference p, CycleBranch cb, Branch b
            where p.institutionId = :institutionId and p.applicationId = :applicationId
              and cb.id = p.cycleBranchId and b.id = cb.branchId
            order by p.preferenceOrder""")
    List<ChosenBranch> findChosen(UUID institutionId, UUID applicationId);

    record ChosenBranch(UUID cycleBranchId, String code, String name) {
    }
}
