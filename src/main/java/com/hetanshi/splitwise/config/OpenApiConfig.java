package com.hetanshi.splitwise.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI at /swagger-ui.html.
 * To try protected endpoints: call /api/auth/login, copy the token,
 * click "Authorize" and paste it (without "Bearer ").
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Splitwise-style Expense Sharing API",
                version = "1.0",
                description = "Groups, shared expenses with four split types, balances, "
                        + "debt simplification and settlements."),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {
}
