package com.yisoft.backlog.common.error;

import org.springframework.http.HttpStatus;

/**
 * La solicitud está bien formada pero viola una regla de negocio, por ejemplo regresar un ítem sin justificación.
 */
public class RegistroInvalidoException extends ExcepcionNegocio {

    public RegistroInvalidoException(String detalle) {
        super(detalle);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }

    @Override
    public String titulo() {
        return "Regla de negocio incumplida";
    }
}
