package com.admitflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Swagger UI at /swagger-ui.html, OpenAPI JSON at /v3/api-docs. Conventions: docs/design/api-conventions.md. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI admitFlowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("AdmitFlow API")
                        .version("v1")
                        .description("Admissions and seat allotment for Vidyanidhi Institute of Engineering. "
                                + "Responses follow JSON:API v1.1 (application/vnd.api+json), except /api/v1/health."))
                // Bearer token from POST /api/v1/auth/login (login arrives in a later task)
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")));
    }
}
