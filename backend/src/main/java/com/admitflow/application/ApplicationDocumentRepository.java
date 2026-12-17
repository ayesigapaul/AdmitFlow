package com.admitflow.application;

import com.admitflow.tenant.TenantRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationDocumentRepository extends TenantRepository<ApplicationDocument> {

    @Query("""
            select new com.admitflow.application.ApplicationDocumentRepository$Slot(
                d.id, t.documentCode, t.documentName, d.requiredFlag, d.currentStatus,
                (select r.rejectionReason from DocumentReview r, DocumentSubmission s
                 where d.currentStatus = 'REJECTED' and s.institutionId = d.institutionId
                   and s.applicationDocumentId = d.id and r.documentSubmissionId = s.id
                 order by r.reviewedAt desc limit 1))
            from ApplicationDocument d, DocumentType t
            where d.institutionId = :institutionId and d.applicationId = :applicationId and t.id = d.documentTypeId
            order by t.documentCode""")
    List<Slot> findSlots(UUID institutionId, UUID applicationId);

    @Query("""
            select d from ApplicationDocument d
            where d.institutionId = :institutionId and d.applicationId = :applicationId and d.id = :id""")
    Optional<ApplicationDocument> findOnApplication(UUID institutionId, UUID applicationId, UUID id);

    /** True when the application has required documents and every one is verified. */
    @Query("""
            select count(d) > 0 and sum(case when d.currentStatus = 'VERIFIED' then 0 else 1 end) = 0
            from ApplicationDocument d
            where d.institutionId = :institutionId and d.applicationId = :applicationId and d.requiredFlag = true""")
    boolean allRequiredVerified(UUID institutionId, UUID applicationId);

    /** {@code rejectionReason}: the verifier's reason while the document stands rejected, else null (R6). */
    record Slot(UUID id, String code, String name, boolean required, String status, String rejectionReason) {
    }
}
