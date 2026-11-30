package com.yisoft.backlog.auth;

/**
 * Access token entregado al front; el token de refresco viaja solo en la cookie HttpOnly.
 */
public record TokenResponse(String accessToken, String tipo, long expiraEnSegundos) {

    static TokenResponse de(SesionEmitida sesion) {
        return new TokenResponse(sesion.accessToken(), "Bearer", sesion.duracionAccess().toSeconds());
    }
}
