package com.physiocare.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8089}")
    private String serverPort;

    @Value("${springdoc.api-docs.path:/v3/api-docs}")
    private String apiDocsPath;

    @Value("${springdoc.swagger-ui.path:/swagger-ui.html}")
    private String swaggerUiPath;

    @Bean
    public OpenAPI openAPI() {
        String serverUrl = "http://localhost:" + serverPort;

        return new OpenAPI()
                .info(new Info()
                        .title("PhysioCare API")
                        .version("1.0.0")
                        .description("""
                                Physiotherapy & Rehabilitation Center Management Platform REST API.

                                ## Authentication
                                All endpoints (except `/api/v1/auth/**`) require a valid JWT Bearer token.

                                ### Login Flow
                                1. POST `/api/v1/auth/login` with username/password
                                2. Receive `accessToken` (15 min) and `refreshToken` (7 days)
                                3. Include `Authorization: Bearer <accessToken>` in subsequent requests
                                4. When access token expires, POST `/api/v1/auth/refresh` with refresh token

                                ## Role-Based Access Control
                                | Role | Permissions |
                                |------|-------------|
                                | ADMIN | Full system access |
                                | THERAPIST | Clinical schedules, treatment sessions, exercises |
                                | RECEPTIONIST | Daily desk, queue, invoices, payments, patient registration |
                                | PATIENT | Portal access (future) |
                                | AUDITOR | Read-only compliance (future) |

                                Permissions are checked via `@PreAuthorize("hasAuthority('PERMISSION_NAME')")`.

                                ## Identifier Formats
                                - Patient UID: `PHY-YYYY-NNNN` (e.g., `PHY-2026-0001`)
                                - Appointment: `APT-YYYYMMDD-NNN` (e.g., `APT-20261210-003`)
                                - Invoice: `INV-YYYYMMDD-NNN` (e.g., `INV-20261210-014`)
                                - Payment: `PAY-YYYYMMDD-NNN` (e.g., `PAY-20261210-009`)

                                ## Error Format (RFC 9457 Problem Details)
                                ```json
                                {
                                  "type": "about:blank",
                                  "title": "Constraint Violation",
                                  "status": 400,
                                  "detail": "Validation failed",
                                  "instance": "/api/v1/patients",
                                  "errors": [
                                    { "field": "phone", "message": "must be unique" }
                                  ]
                                }
                                ```
                                """)
                        .license(new License()
                                .name("Proprietary")
                                .url("https://physiocare.local/license"))
                        .contact(new io.swagger.v3.oas.models.info.Contact()
                                .name("PhysioCare Team")
                                .email("dev@physiocare.local")))
                .servers(List.of(
                        new Server().url(serverUrl).description("Local Development"),
                        new Server().url("https://api.physiocare.local").description("Production")
                ))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .components(new Components()
                        .addSecuritySchemes("bearerAuth", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT Authorization header using the Bearer scheme. Example: \"Authorization: Bearer {token}\"")));
    }
}