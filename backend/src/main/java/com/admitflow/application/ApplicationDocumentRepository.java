package com.admitflow.application;

import com.admitflow.tenant.TenantRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;

public interface ApplicationDocumentRepository extends TenantRepository<ApplicationDocument> {

    @Query("""
            select new com.admitflow.application.ApplicationDocumentRepository$Slot(
                d.id, t.documentCode, t.documentName, d.requiredFlag, d.currentStatus)
            from ApplicationDocument d, DocumentType t
            where d.institutionId = :institutionId and d.applicationId = :applicationId and t.id = d.documentTypeId
            order by t.documentCode""")
    List<Slot> findSlots(UUID institutionId, UUID applicationId);

    record Slot(UUID id, String code, String name, boolean required, String status) {
    }
}
