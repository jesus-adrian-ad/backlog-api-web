package com.yisoft.backlog.auth;

import java.time.Duration;

/**
 * Resultado de iniciar o renovar sesión: access token, su vigencia y el token de refresco en claro para la cookie.
 */
public record SesionEmitida(String accessToken, Duration duracionAccess, String tokenRefresco, boolean persistente) {
}
