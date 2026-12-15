package com.hcl.vms.visitor.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 3 / Swagger documentation metadata for visitor-service.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "VMS Visitor Service API (JFS-50)",
                version = "v1",
                description = "REST endpoints for visitor profiles, host pre-registration (FR1), "
                        + "walk-in requests (FR2), blacklist-checked approvals (FR3), and scheduling",
                contact = @Contact(name = "HCL Full Stack Capstone Team")),
        servers = {
                @Server(url = "http://localhost:8082", description = "Direct visitor-service"),
                @Server(url = "http://localhost:8080", description = "API Gateway")
        })
public class OpenApiConfig {
}
