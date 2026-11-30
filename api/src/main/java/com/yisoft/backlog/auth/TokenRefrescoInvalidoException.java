package com.yisoft.backlog.auth;

import com.yisoft.backlog.common.error.ExcepcionNegocio;
import org.springframework.http.HttpStatus;

/**
 * El token de refresco falta, no existe, expiró o ya fue usado.
 */
public class TokenRefrescoInvalidoException extends ExcepcionNegocio {

    public TokenRefrescoInvalidoException() {
        super("La sesión expiró; vuelve a iniciar sesión");
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNAUTHORIZED;
    }

    @Override
    public String titulo() {
        return "Sesión inválida";
    }
}
