package com.admitflow.application;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.api.jsonapi.JsonApi.Identifier;
import com.admitflow.api.jsonapi.JsonApi.Relationship;
import com.admitflow.api.jsonapi.JsonApi.Resource;
import com.admitflow.application.Application.Scores;
import com.admitflow.application.ApplicationService.Details;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Fixed paths (BRD A.3). Shapes: api-conventions §7.2 and §7.3. Only applicants may POST (SecurityConfig). */
@Tag(name = "Applications")
@RestController
@RequestMapping(path = "/api/v1/applications", produces = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
public class ApplicationController {

    private static final Set<String> INCLUDES = Set.of("documents", "preferences", "category");

    private final ApplicationService service;

    ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @Operation(summary = "Applicant submits an application")
    @PostMapping(consumes = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
    ResponseEntity<JsonApi.Document> submit(@Valid @RequestBody SubmitRequest request) {
        JsonApi.requireType(request.data().type(), "applications");
        SubmitRequest.Attributes a = request.data().attributes();
        SubmitRequest.Relationships r = request.data().relationships();
        Details details = service.submit(a.dateOfBirth(), a.cetRollNumber(),
                new Scores(a.cetPercentile(), a.mathematicsPercentile(), a.physicsPercentile()),
                r.category().data().id(),
                r.preferredBranches().data().stream().map(SubmitRequest.BranchId::id).toList());
        return ResponseEntity.created(URI.create("/api/v1/applications/" + details.application().getId()))
                .body(JsonApi.Document.of(resource(details)));
    }

    @Operation(summary = "One application with its status",
            description = "For the owning applicant and staff of the same institution; a 404 for anyone else.")
    @GetMapping("/{id}")
    JsonApi.Document get(@PathVariable UUID id, @RequestParam(defaultValue = "") List<String> include) {
        if (!INCLUDES.containsAll(include)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BAD_QUERY_PARAMETER", "Unsupported include",
                    "Supported values: documents, preferences, category.", Map.of("parameter", "include"));
        }
        Details details = service.get(id);
        return new JsonApi.Document(resource(details), included(details, include));
    }

    private static Resource resource(Details d) {
        Application a = d.application();
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("applicationNumber", a.getApplicationNumber());
        attributes.put("status", a.getApplicationStatus());
        attributes.put("submittedAt", a.getSubmittedAt());
        attributes.put("cetPercentile", a.getCetPercentile());
        attributes.put("mathematicsPercentile", a.getMathematicsPercentile());
        attributes.put("physicsPercentile", a.getPhysicsPercentile());
        attributes.put("cancellationReason", a.getCancellationReason());
        return new Resource("applications", a.getId().toString(), attributes, Map.of(
                "category", new Relationship(new Identifier("admission-categories", a.getCategoryId().toString())),
                "preferredBranches", new Relationship(d.branches().stream()
                        .map(b -> new Identifier("cycle-branches", b.cycleBranchId().toString())).toList()),
                "documents", new Relationship(d.documents().stream()
                        .map(s -> new Identifier("application-documents", s.id().toString())).toList())));
    }

    private static List<Resource> included(Details d, List<String> include) {
        List<Resource> included = new ArrayList<>();
        if (include.contains("category")) {
            included.add(new Resource("admission-categories", d.category().getId().toString(),
                    Map.of("code", d.category().getCategoryCode(), "name", d.category().getDisplayName()), null));
        }
        if (include.contains("preferences")) {
            d.branches().forEach(b -> included.add(new Resource("cycle-branches", b.cycleBranchId().toString(),
                    Map.of("branchCode", b.code(), "branchName", b.name()), null)));
        }
        if (include.contains("documents")) {
            d.documents().forEach(s -> included.add(new Resource("application-documents", s.id().toString(),
                    documentAttributes(s), null)));
        }
        return included;
    }

    /** Also used by the verify response, so both show a document the same way. */
    public static Map<String, Object> documentAttributes(ApplicationDocumentRepository.Slot s) {
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("documentCode", s.code());
        attributes.put("documentName", s.name());
        attributes.put("required", s.required());
        attributes.put("currentStatus", s.status());
        attributes.put("rejectionReason", s.rejectionReason());
        return attributes;
    }

    record SubmitRequest(@NotNull @Valid Data data) {

        record Data(@NotBlank String type, @NotNull @Valid Attributes attributes,
                    @NotNull @Valid Relationships relationships) {
        }

        record Attributes(@NotNull @Past LocalDate dateOfBirth,
                          @NotBlank @Size(max = 50) String cetRollNumber,
                          @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 3)
                          BigDecimal cetPercentile,
                          @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 3)
                          BigDecimal mathematicsPercentile,
                          @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 3)
                          BigDecimal physicsPercentile) {

            @Override
            public String toString() {   // personal data must never be printed (BRD A.4)
                return "Attributes[***]";
            }
        }

        record Relationships(@NotNull @Valid Category category, @NotNull @Valid Branches preferredBranches) {
        }

        record Category(@NotNull @Valid CategoryId data) {
        }

        record CategoryId(@NotNull @Pattern(regexp = "admission-categories") String type, @NotNull UUID id) {
        }

        record Branches(@NotEmpty List<@NotNull @Valid BranchId> data) {
        }

        record BranchId(@NotNull @Pattern(regexp = "cycle-branches") String type, @NotNull UUID id) {
        }
    }
}
