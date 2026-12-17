package com.admitflow.document;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.application.Application;
import com.admitflow.application.ApplicationDocument;
import com.admitflow.application.ApplicationDocumentRepository;
import com.admitflow.application.ApplicationDocumentRepository.Slot;
import com.admitflow.application.ApplicationRepository;
import com.admitflow.tenant.CurrentTenant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A verifier verifies or rejects one document (BRD R6, R7). Only VERIFIER staff get here (SecurityConfig). */
@Service
public class DocumentVerificationService {

    private final ApplicationRepository applications;
    private final ApplicationDocumentRepository slots;
    private final DocumentSubmissionRepository submissions;
    private final DocumentReviewRepository reviews;

    DocumentVerificationService(ApplicationRepository applications, ApplicationDocumentRepository slots,
                                DocumentSubmissionRepository submissions, DocumentReviewRepository reviews) {
        this.applications = applications;
        this.slots = slots;
        this.submissions = submissions;
        this.reviews = reviews;
    }

    /** {@code rejectionReason} is required for REJECTED (checked by the controller) and ignored for VERIFIED. */
    @Transactional
    public Result review(UUID applicationId, UUID slotId, String decision, String rejectionReason) {
        UUID institutionId = CurrentTenant.institutionId();
        // lock the application first: two decisions on one application can't both decide its status
        Application application = CurrentTenant.require(applications.findForUpdate(institutionId, applicationId));
        ApplicationDocument slot = CurrentTenant.require(slots.findOnApplication(institutionId, applicationId, slotId));
        if (application.isCancelled()) {
            throw conflict("APPLICATION_CANCELLED", "Application cancelled", "A cancelled application is not reviewed.");
        }
        DocumentSubmission current = submissions.findCurrent(institutionId, slotId).orElseThrow(() -> conflict(
                "NO_SUBMISSION_TO_REVIEW", "Nothing to review", "No file has been uploaded for this document yet."));

        boolean verified = "VERIFIED".equals(decision);
        DocumentReview review = reviews.save(new DocumentReview(institutionId, current.getId(), CurrentTenant.userId(),
                decision, verified ? null : rejectionReason.trim()));
        slot.setCurrentStatus(decision);
        application.documentsChecked(slots.allRequiredVerified(institutionId, applicationId));

        Slot shown = slots.findSlots(institutionId, applicationId).stream()
                .filter(s -> s.id().equals(slotId)).findFirst().orElseThrow();
        return new Result(review, shown);
    }

    private static ApiException conflict(String code, String title, String detail) {
        return new ApiException(HttpStatus.CONFLICT, code, title, detail);
    }

    public record Result(DocumentReview review, Slot document) {
    }
}
