package com.yisoft.backlog.common.error;

import org.springframework.http.HttpStatus;

/**
 * Se lanza cuando el recurso solicitado no existe o no es visible para el usuario.
 */
public class RecursoNoEncontradoException extends ExcepcionNegocio {

    public RecursoNoEncontradoException(String detalle) {
        super(detalle);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.NOT_FOUND;
    }

    @Override
    public String titulo() {
        return "Recurso no encontrado";
    }
}
