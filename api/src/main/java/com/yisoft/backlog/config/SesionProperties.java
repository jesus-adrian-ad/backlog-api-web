package com.yisoft.backlog.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Parámetros de la sesión: firma del JWT, emisor, vigencia de los tokens y atributos de la cookie de refresco.
 */
@Validated
@ConfigurationProperties("backlog.sesion")
public record SesionProperties(
        @NotBlank String secretoJwt,
        @NotBlank String emisor,
        @NotNull Duration duracionAccess,
        @NotNull Duration duracionRefresh,
        boolean cookieSegura) {
}
