package com.admitflow.application;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.api.jsonapi.NotFoundException;
import com.admitflow.applicant.Applicant;
import com.admitflow.applicant.ApplicantRepository;
import com.admitflow.application.Application.Scores;
import com.admitflow.application.ApplicationDocumentRepository.Slot;
import com.admitflow.application.BranchPreferenceRepository.ChosenBranch;
import com.admitflow.cycle.AdmissionCategory;
import com.admitflow.cycle.AdmissionCategoryRepository;
import com.admitflow.cycle.AdmissionCycleRepository;
import com.admitflow.cycle.DocumentRequirementRule;
import com.admitflow.tenant.CurrentTenant;
import com.admitflow.tenant.InstitutionRepository;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Submitting an application and reading it back (BRD R4, R5, R8, Rule 4). */
@Service
public class ApplicationService {

    private static final int MAX_PREFERENCES = 5;
    private static final Map<String, String> BRANCHES = Map.of("pointer", "/data/relationships/preferredBranches");

    private final InstitutionRepository institutions;
    private final ApplicantRepository applicants;
    private final AdmissionCycleRepository cycles;
    private final AdmissionCategoryRepository categories;
    private final ApplicationRepository applications;
    private final BranchPreferenceRepository preferences;
    private final ApplicationDocumentRepository documents;

    ApplicationService(InstitutionRepository institutions, ApplicantRepository applicants,
                       AdmissionCycleRepository cycles, AdmissionCategoryRepository categories,
                       ApplicationRepository applications, BranchPreferenceRepository preferences,
                       ApplicationDocumentRepository documents) {
        this.institutions = institutions;
        this.applicants = applicants;
        this.cycles = cycles;
        this.categories = categories;
        this.applications = applications;
        this.preferences = preferences;
        this.documents = documents;
    }

    /** {@code branchIds}: cycle branches, first choice first. */
    @Transactional
    public Details submit(LocalDate dateOfBirth, String cetRollNumber, Scores scores, UUID categoryId, List<UUID> branchIds) {
        UUID institutionId = CurrentTenant.institutionId();
        Applicant applicant = CurrentTenant.require(
                applicants.findByInstitutionIdAndId(institutionId, CurrentTenant.userId()));
        UUID cycleId = cycles.findOpen(institutionId)
                .orElseThrow(() -> conflict("APPLICATIONS_CLOSED", "Applications are closed",
                        "The institution is not taking applications now.")).getId();

        checkPreferences(institutionId, cycleId, branchIds);
        CurrentTenant.require(categories.findByInstitutionIdAndId(institutionId, categoryId)
                .filter(AdmissionCategory::isActiveStatus));
        List<DocumentRequirementRule> rules = cycles.findDocumentRules(institutionId, cycleId, categoryId);
        if (rules.stream().noneMatch(DocumentRequirementRule::isRequiredFlag)) {
            // without required documents an application would count as "fully verified" with nothing checked (R7)
            throw conflict("CYCLE_NOT_READY", "Applications are not ready",
                    "The institution has not set up its required documents yet.");
        }

        long number = institutions.nextApplicationNumber(institutionId);   // also the lock that makes the next check safe
        String roll = cetRollNumber.trim().toUpperCase(Locale.ROOT);
        if (applications.existsDuplicate(institutionId, cycleId, applicant.getId(), roll)) {
            throw conflict("DUPLICATE_APPLICATION", "Duplicate application",
                    "An application with these details already exists.");
        }

        applicant.setDateOfBirth(dateOfBirth);
        // shortcut: zero-padded so text order = number order up to 999,999 per institution; widen the padding before that
        Application application = applications.save(new Application(institutionId, cycleId, applicant.getId(),
                String.format(Locale.ROOT, "APP-%06d", number), roll, categoryId, scores));
        for (int i = 0; i < branchIds.size(); i++) {
            preferences.save(new BranchPreference(institutionId, cycleId, application.getId(), branchIds.get(i), i + 1));
        }
        createSlots(institutionId, application.getId(), rules);
        return details(institutionId, application);
    }

    /** Staff see every application of their institution, applicants only their own. Anything else is a 404. */
    @Transactional(readOnly = true)
    public Details get(UUID id) {
        UUID institutionId = CurrentTenant.institutionId();
        return details(institutionId, CurrentTenant.require(applications.findByInstitutionIdAndId(institutionId, id)
                .filter(a -> CurrentTenant.isStaff() || a.getApplicantId().equals(CurrentTenant.userId()))));
    }

    private void checkPreferences(UUID institutionId, UUID cycleId, List<UUID> branchIds) {
        if (branchIds.size() > MAX_PREFERENCES) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "TOO_MANY_PREFERENCES", "Too many branches",
                    "Choose at most " + MAX_PREFERENCES + " branches.", BRANCHES);
        }
        if (new HashSet<>(branchIds).size() < branchIds.size()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "VALIDATION_FAILED", "Invalid attribute",
                    "Each branch can be chosen only once.", BRANCHES);
        }
        if (cycles.countOffered(institutionId, cycleId, branchIds) < branchIds.size()) {
            throw new NotFoundException();   // unknown, another institution's, or not offered in this cycle: all the same
        }
    }

    /** One slot per document, even when a general rule and a category rule both ask for it. */
    private void createSlots(UUID institutionId, UUID applicationId, List<DocumentRequirementRule> rules) {
        Map<UUID, DocumentRequirementRule> byDocument = new LinkedHashMap<>();
        for (DocumentRequirementRule rule : rules) {
            byDocument.merge(rule.getDocumentTypeId(), rule, (first, second) -> first.isRequiredFlag() ? first : second);
        }
        byDocument.values().forEach(rule -> documents.save(new ApplicationDocument(
                institutionId, applicationId, rule.getDocumentTypeId(), rule.getId(), rule.isRequiredFlag())));
    }

    private Details details(UUID institutionId, Application application) {
        return new Details(application,
                categories.findByInstitutionIdAndId(institutionId, application.getCategoryId()).orElseThrow(),
                preferences.findChosen(institutionId, application.getId()),
                documents.findSlots(institutionId, application.getId()));
    }

    private static ApiException conflict(String code, String title, String detail) {
        return new ApiException(HttpStatus.CONFLICT, code, title, detail);
    }

    record Details(Application application, AdmissionCategory category, List<ChosenBranch> branches, List<Slot> documents) {
    }
}
