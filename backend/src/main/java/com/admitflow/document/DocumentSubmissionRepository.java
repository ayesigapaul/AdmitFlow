package com.admitflow.document;

import com.admitflow.tenant.TenantRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface DocumentSubmissionRepository extends TenantRepository<DocumentSubmission> {

    /** The latest upload for a document slot: the one a verifier reviews. */
    @Query("""
            select s from DocumentSubmission s
            where s.institutionId = :institutionId and s.applicationDocumentId = :slotId
            order by s.versionNumber desc limit 1""")
    Optional<DocumentSubmission> findCurrent(UUID institutionId, UUID slotId);
}
