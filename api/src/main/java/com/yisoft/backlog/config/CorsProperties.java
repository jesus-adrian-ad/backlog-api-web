package com.yisoft.backlog.config;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Orígenes del front autorizados a consumir la API con credenciales.
 */
@Validated
@ConfigurationProperties("backlog.cors")
public record CorsProperties(@NotEmpty List<String> origenesPermitidos) {
}
