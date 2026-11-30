package com.yisoft.backlog.auth;

import com.yisoft.backlog.config.SesionProperties;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * Construye la cookie HttpOnly del token de refresco, limitada a las rutas de autenticación y con SameSite=Strict.
 * Si la sesión no es persistente la cookie dura lo que el navegador esté abierto.
 */
@Component
@RequiredArgsConstructor
class CookieRefresco {

    static final String NOMBRE = "backlog_refresh";
    private static final String RUTA = "/api/v1/auth";

    private final SesionProperties propiedades;

    ResponseCookie crear(SesionEmitida sesion) {
        ResponseCookie.ResponseCookieBuilder cookie = base(sesion.tokenRefresco());
        if (sesion.persistente()) {
            cookie.maxAge(propiedades.duracionRefresh());
        }
        return cookie.build();
    }

    ResponseCookie expirada() {
        return base("").maxAge(Duration.ZERO).build();
    }

    private ResponseCookie.ResponseCookieBuilder base(String valor) {
        return ResponseCookie.from(NOMBRE, valor)
                .httpOnly(true)
                .secure(propiedades.cookieSegura())
                .sameSite("Strict")
                .path(RUTA);
    }
}
