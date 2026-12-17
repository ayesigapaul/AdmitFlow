package com.admitflow.auth;

import com.admitflow.api.jsonapi.ApiException;
import com.admitflow.api.jsonapi.JsonApi;
import com.admitflow.auth.StaffTokens.StaffSession;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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

/** {@code POST /api/v1/auth/login}: fixed path (BRD A.3). Shape: api-conventions §7.1. */
@Tag(name = "Auth")
@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final StaffLoginService loginService;

    AuthController(StaffLoginService loginService) {
        this.loginService = loginService;
    }

    @Operation(summary = "Staff sign in", description = "Returns a Bearer access token. Every failure is the same 401.")
    @PostMapping(path = "/login",
            consumes = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE},
            produces = {JsonApi.MEDIA_TYPE, MediaType.APPLICATION_JSON_VALUE})
    ResponseEntity<JsonApi.Document> login(@Valid @RequestBody LoginRequest request) {
        if (!"sessions".equals(request.data().type())) {
            // JSON:API: a POST with the wrong resource type is a 409
            throw new ApiException(HttpStatus.CONFLICT, "TYPE_MISMATCH", "Wrong resource type",
                    "This endpoint creates resources of type 'sessions'.");
        }
        LoginRequest.Attributes a = request.data().attributes();
        StaffSession session = loginService.login(a.institutionCode(), a.loginIdentifier(), a.password());
        return ResponseEntity.status(HttpStatus.CREATED).body(document(session));
    }

    private static JsonApi.Document document(StaffSession s) {
        String staffId = s.staffAccountId().toString();
        JsonApi.Resource session = new JsonApi.Resource("sessions", s.sessionId().toString(),
                Map.of("accessToken", s.accessToken(), "tokenType", "Bearer", "expiresAt", s.expiresAt()),
                Map.of("staffAccount", new JsonApi.Relationship(new JsonApi.Identifier("staff-accounts", staffId))));
        JsonApi.Resource staff = new JsonApi.Resource("staff-accounts", staffId,
                Map.of("fullName", s.fullName(), "roles", s.roles()), null);
        return new JsonApi.Document(session, List.of(staff));
    }

    record LoginRequest(@NotNull @Valid Data data) {

        record Data(@NotBlank String type, @NotNull @Valid Attributes attributes) {
        }

        record Attributes(@NotBlank @Size(max = 40) String institutionCode,
                          @NotBlank @Size(max = 254) String loginIdentifier,
                          @NotBlank @Size(max = 200) String password) {

            @Override
            public String toString() {   // records print every field by default; never print the password
                return "Attributes[institutionCode=" + institutionCode + ", password=***]";
            }
        }
    }
}
