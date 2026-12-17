package com.admitflow.document;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.api.jsonapi.JsonApi.Identifier;
import com.admitflow.api.jsonapi.JsonApi.Relationship;
import com.admitflow.api.jsonapi.JsonApi.Resource;
import com.admitflow.application.ApplicationController;
import com.admitflow.document.DocumentVerificationService.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Fixed path (BRD A.3). Shape: api-conventions §7.4. {@code docId} is the document slot on the application. */
@Tag(name = "Documents")
@RestController
class DocumentVerificationController {

    private final DocumentVerificationService service;

    DocumentVerificationController(DocumentVerificationService service) {
        this.service = service;
    }

    @Operation(summary = "Verifier verifies or rejects one document",
            description = "Reviews the latest upload. A rejection needs a reason, which the applicant sees.")
    @PostMapping(path = "/api/v1/applications/{id}/documents/{docId}/verify",
            consumes = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE},
            produces = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
    ResponseEntity<JsonApi.Document> verify(@PathVariable UUID id, @PathVariable UUID docId,
                                            @Valid @RequestBody ReviewRequest request) {
        JsonApi.requireType(request.data().type(), "document-reviews");
        ReviewRequest.Attributes a = request.data().attributes();
        if ("REJECTED".equals(a.decision()) && (a.rejectionReason() == null || a.rejectionReason().isBlank())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_FAILED", "Invalid attribute",
                    "A rejection needs a reason the applicant can act on.",
                    Map.of("pointer", "/data/attributes/rejectionReason"));
        }
        Result result = service.review(id, docId, a.decision(), a.rejectionReason());

        String slotId = result.document().id().toString();
        Resource review = new Resource("document-reviews", result.review().getId().toString(),
                Map.of("decision", result.review().getDecision(), "reviewedAt", result.review().getReviewedAt()),
                Map.of("document", new Relationship(new Identifier("application-documents", slotId))));
        Resource slot = new Resource("application-documents", slotId,
                ApplicationController.documentAttributes(result.document()), null);
        return ResponseEntity.status(HttpStatus.CREATED).body(new JsonApi.Document(review, List.of(slot)));
    }

    record ReviewRequest(@NotNull @Valid Data data) {

        record Data(@NotBlank String type, @NotNull @Valid Attributes attributes) {
        }

        record Attributes(@NotNull @Pattern(regexp = "VERIFIED|REJECTED", message = "must be VERIFIED or REJECTED")
                          String decision,
                          @Size(max = 500) String rejectionReason) {

            @Override
            public String toString() {
                return "Attributes[decision=" + decision + "]";
            }
        }
    }
}
