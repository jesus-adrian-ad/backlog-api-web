package com.yisoft.backlog.common.error;

import org.springframework.http.HttpStatus;

/**
 * La operación choca con el estado actual de los datos, por ejemplo un nombre duplicado o un padre archivado.
 */
public class ConflictoException extends ExcepcionNegocio {

    public ConflictoException(String detalle) {
        super(detalle);
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.CONFLICT;
    }

    @Override
    public String titulo() {
        return "Conflicto";
    }
}
