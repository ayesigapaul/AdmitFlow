package com.admitflow.application;

import com.admitflow.tenant.TenantRepository;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends TenantRepository<Application> {

    /** Same person or same CET roll number in this cycle (R8). The mobile is already unique per applicant account. */
    @Query("""
            select count(a) > 0 from Application a
            where a.institutionId = :institutionId and a.admissionCycleId = :cycleId
              and (a.applicantId = :applicantId or upper(a.cetRollNumber) = :cetRollNumber)""")
    boolean existsDuplicate(UUID institutionId, UUID cycleId, UUID applicantId, String cetRollNumber);
}
