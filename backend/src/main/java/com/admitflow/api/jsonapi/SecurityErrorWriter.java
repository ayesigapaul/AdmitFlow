package com.admitflow.api.jsonapi;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Spring Security rejects requests in filters, before any controller, so {@link ApiExceptionHandler} never sees them.
 * This writes the same JSON:API error body for those: 401 (no or bad token) and 403 (role not allowed).
 */
@Component
public class SecurityErrorWriter implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper json;

    public SecurityErrorWriter(ObjectMapper json) {
        this.json = json;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException e)
            throws IOException {
        write(response, ApiExceptionHandler.error(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Not signed in",
                "Sign in and send the access token as 'Authorization: Bearer <token>'.", null));
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException e)
            throws IOException {
        write(response, ApiExceptionHandler.error(HttpStatus.FORBIDDEN, "FORBIDDEN_ROLE", "Not allowed",
                "Your role is not allowed to do this.", null));
    }

    private void write(HttpServletResponse response, JsonApi.Error error) throws IOException {
        response.setStatus(Integer.parseInt(error.status()));
        response.setContentType(JsonApi.MEDIA_TYPE);
        json.writeValue(response.getOutputStream(), new JsonApi.Errors(List.of(error)));
    }
}
