package com.admitflow.cycle;

import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.api.jsonapi.JsonApi.Resource;
import com.admitflow.tenant.CurrentTenant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** What the application form offers, for the signed-in user's institution (api-conventions §7.12). */
@Tag(name = "Application form")
@RestController
@RequestMapping(path = "/api/v1", produces = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
class FormOptionsController {

    private final AdmissionCycleRepository cycles;
    private final AdmissionCategoryRepository categories;

    FormOptionsController(AdmissionCycleRepository cycles, AdmissionCategoryRepository categories) {
        this.cycles = cycles;
        this.categories = categories;
    }

    @Operation(summary = "Branches of the cycle open for applications", description = "Empty when no cycle is open.")
    @GetMapping("/cycle-branches")
    @Transactional(readOnly = true)
    JsonApi.Document branches() {
        UUID institutionId = CurrentTenant.institutionId();
        return new JsonApi.Document(cycles.findOpen(institutionId)
                .map(c -> cycles.findOffered(institutionId, c.getId())).orElse(List.of()).stream()
                .map(b -> new Resource("cycle-branches", b.cycleBranchId().toString(),
                        Map.of("branchCode", b.code(), "branchName", b.name()), null))
                .toList(), null);
    }

    @Operation(summary = "Categories an applicant can choose")
    @GetMapping("/admission-categories")
    @Transactional(readOnly = true)
    JsonApi.Document categories() {
        return new JsonApi.Document(categories.findActive(CurrentTenant.institutionId()).stream()
                .map(c -> new Resource("admission-categories", c.getId().toString(),
                        Map.of("code", c.getCategoryCode(), "name", c.getDisplayName()), null))
                .toList(), null);
    }
}
