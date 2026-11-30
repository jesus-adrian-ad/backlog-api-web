package com.yisoft.backlog.common.error;

import org.springframework.http.HttpStatus;

/**
 * Base de los errores esperados del dominio; cada subtipo define el estado HTTP y el título del ProblemDetail.
 */
public abstract class ExcepcionNegocio extends RuntimeException {

    protected ExcepcionNegocio(String detalle) {
        super(detalle);
    }

    public abstract HttpStatus estado();

    public abstract String titulo();
}
