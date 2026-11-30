package com.yisoft.backlog.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Metadatos de la documentación OpenAPI y esquema de autenticación Bearer para probar desde Swagger UI.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "Gestor de Backlog API", version = "v1"),
        security = @SecurityRequirement(name = OpenApiConfig.ESQUEMA_BEARER))
@SecurityScheme(
        name = OpenApiConfig.ESQUEMA_BEARER,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
public class OpenApiConfig {

    static final String ESQUEMA_BEARER = "bearer";
}
