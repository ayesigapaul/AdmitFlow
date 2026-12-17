package com.admitflow.cycle;

import com.admitflow.tenant.TenantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface AdmissionCategoryRepository extends TenantRepository<AdmissionCategory> {

    @Query("""
            select c from AdmissionCategory c
            where c.institutionId = :institutionId and c.activeStatus = true order by c.categoryCode""")
    List<AdmissionCategory> findActive(UUID institutionId);
}
