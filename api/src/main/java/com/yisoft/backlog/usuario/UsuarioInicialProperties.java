package com.yisoft.backlog.usuario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Credenciales del usuario que se crea al arrancar si aún no existe.
 */
@Validated
@ConfigurationProperties("backlog.usuario-inicial")
public record UsuarioInicialProperties(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(min = 12) String password) {
}
