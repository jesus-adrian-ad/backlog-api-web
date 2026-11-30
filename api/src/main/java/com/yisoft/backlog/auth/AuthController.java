package com.yisoft.backlog.auth;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de sesión: login, renovación del access token y logout.
 */
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final CookieRefresco cookieRefresco;

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest solicitud) {
        return conCookie(authService.iniciarSesion(solicitud.usuario(), solicitud.password(), solicitud.recordarSesion()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refrescar(
            @CookieValue(name = CookieRefresco.NOMBRE, required = false) String tokenRefresco) {
        return conCookie(authService.refrescar(tokenRefresco));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = CookieRefresco.NOMBRE, required = false) String tokenRefresco) {
        authService.cerrarSesion(tokenRefresco);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieRefresco.expirada().toString())
                .build();
    }

    private ResponseEntity<TokenResponse> conCookie(SesionEmitida sesion) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieRefresco.crear(sesion).toString())
                .body(TokenResponse.de(sesion));
    }
}
