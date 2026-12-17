package com.admitflow.applicant;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.applicant.ApplicantAccountService.Session;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public: applicants register and sign in. Shape: api-conventions §7.11. */
@Tag(name = "Applicant account")
@RestController
@RequestMapping(path = "/api/v1",
        consumes = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE},
        produces = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
class ApplicantAccountController {

    private static final String INDIAN_MOBILE = "[\\s-]*(?:(?:\\+?91|0)[\\s-]*)?[6-9](?:[\\s-]*[0-9]){9}[\\s-]*";

    private final ApplicantAccountService accounts;

    ApplicantAccountController(ApplicantAccountService accounts) {
        this.accounts = accounts;
    }

    @Operation(summary = "Applicant registers", description = "A mobile number or email already registered is a 409.")
    @PostMapping("/applicants")
    ResponseEntity<JsonApi.Document> register(@Valid @RequestBody RegisterRequest request) {
        requireType(request.data().type(), "applicants");
        RegisterRequest.Attributes a = request.data().attributes();
        Applicant applicant = accounts.register(a.institutionCode(), a.fullName(), a.mobileNumber(), a.email(), a.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(new JsonApi.Document(resource(applicant), null));
    }

    @Operation(summary = "Applicant signs in", description = "Returns a Bearer access token. Every failure is the same 401.")
    @PostMapping("/auth/applicant-login")
    ResponseEntity<JsonApi.Document> login(@Valid @RequestBody LoginRequest request) {
        requireType(request.data().type(), "sessions");
        LoginRequest.Attributes a = request.data().attributes();
        Session s = accounts.login(a.institutionCode(), a.loginIdentifier(), a.password());
        JsonApi.Resource session = new JsonApi.Resource("sessions", s.token().sessionId().toString(),
                Map.of("accessToken", s.token().value(), "tokenType", "Bearer", "expiresAt", s.token().expiresAt()),
                Map.of("applicant", new JsonApi.Relationship(
                        new JsonApi.Identifier("applicants", s.applicant().getId().toString()))));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new JsonApi.Document(session, List.of(resource(s.applicant()))));
    }

    private static JsonApi.Resource resource(Applicant applicant) {
        return new JsonApi.Resource("applicants", applicant.getId().toString(),
                Map.of("fullName", applicant.getFullName()), null);
    }

    private static void requireType(String actual, String expected) {
        if (!expected.equals(actual)) {
            throw new ApiException(HttpStatus.CONFLICT, "TYPE_MISMATCH", "Wrong resource type",
                    "This endpoint creates resources of type '" + expected + "'.");
        }
    }

    record RegisterRequest(@NotNull @Valid Data data) {

        record Data(@NotBlank String type, @NotNull @Valid Attributes attributes) {
        }

        record Attributes(@NotBlank @Size(max = 40) String institutionCode,
                          @NotBlank @Size(max = 180) String fullName,
                          @NotNull @Size(max = 40)
                          @Pattern(regexp = INDIAN_MOBILE, message = "must be a 10-digit Indian mobile number")
                          String mobileNumber,
                          @NotBlank @Size(max = 254) @Email String email,
                          @NotBlank @Size(min = 8, max = 72) String password) {

            @Override
            public String toString() {   // personal data and the password must never be printed (BRD A.4)
                return "Attributes[***]";
            }
        }
    }

    record LoginRequest(@NotNull @Valid Data data) {

        record Data(@NotBlank String type, @NotNull @Valid Attributes attributes) {
        }

        record Attributes(@NotBlank @Size(max = 40) String institutionCode,
                          @NotBlank @Size(max = 254) String loginIdentifier,
                          @NotBlank @Size(max = 200) String password) {

            @Override
            public String toString() {
                return "Attributes[***]";
            }
        }
    }
}
