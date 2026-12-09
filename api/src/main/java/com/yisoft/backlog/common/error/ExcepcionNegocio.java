package com.yisoft.backlog.common.error;

import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Base de los errores esperados del dominio; cada subtipo define el estado HTTP y el título del ProblemDetail,
 * y puede detallar varios errores puntuales (por ejemplo, archivo y línea de un formato inválido).
 */
public abstract class ExcepcionNegocio extends RuntimeException {

    protected ExcepcionNegocio(String detalle) {
        super(detalle);
    }

    public abstract HttpStatus estado();

    public abstract String titulo();

    public Map<String, String> errores() {
        return Map.of();
    }
}
