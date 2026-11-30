package com.yisoft.backlog.auth;

import com.yisoft.backlog.common.error.ExcepcionNegocio;
import org.springframework.http.HttpStatus;

/**
 * Usuario o contraseña incorrectos. El mensaje no distingue cuál de los dos falló.
 */
public class CredencialesInvalidasException extends ExcepcionNegocio {

    public CredencialesInvalidasException() {
        super("Usuario o contraseña incorrectos");
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNAUTHORIZED;
    }

    @Override
    public String titulo() {
        return "Credenciales inválidas";
    }
}
