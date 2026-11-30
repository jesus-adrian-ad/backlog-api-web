package com.yisoft.backlog.auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de inicio de sesión; {@code recordar} (opcional) hace persistente la cookie de refresco.
 */
public record LoginRequest(
        @NotBlank @Size(max = 50) String usuario,
        @NotBlank @Size(max = 200) String password,
        Boolean recordar) {

    public boolean recordarSesion() {
        return Boolean.TRUE.equals(recordar);
    }
}
