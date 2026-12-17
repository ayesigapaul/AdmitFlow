package com.admitflow.application;

import com.admitflow.tenant.TenantRepository;
import java.util.UUID;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationRepository extends TenantRepository<Application> {

    /** Reads and locks the application until the transaction ends: decisions on its documents go one at a time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Application a where a.institutionId = :institutionId and a.id = :id")
    Optional<Application> findForUpdate(UUID institutionId, UUID id);

    /** Same person or same CET roll number in this cycle (R8). The mobile is already unique per applicant account. */
    @Query("""
            select count(a) > 0 from Application a
            where a.institutionId = :institutionId and a.admissionCycleId = :cycleId
              and (a.applicantId = :applicantId or upper(a.cetRollNumber) = :cetRollNumber)""")
    boolean existsDuplicate(UUID institutionId, UUID cycleId, UUID applicantId, String cetRollNumber);
}
