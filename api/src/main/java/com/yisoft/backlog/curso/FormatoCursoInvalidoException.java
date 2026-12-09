package com.yisoft.backlog.curso;

import com.yisoft.backlog.common.error.ExcepcionNegocio;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * El paquete de curso no cumple el formato; {@link #errores()} indica cada problema por archivo y línea.
 */
public class FormatoCursoInvalidoException extends ExcepcionNegocio {

    private final transient Map<String, String> errores;

    public FormatoCursoInvalidoException(Map<String, String> errores) {
        super("El paquete del curso tiene " + errores.size() + (errores.size() == 1 ? " error" : " errores")
                + " de formato");
        this.errores = Collections.unmodifiableMap(new LinkedHashMap<>(errores));
    }

    @Override
    public HttpStatus estado() {
        return HttpStatus.UNPROCESSABLE_CONTENT;
    }

    @Override
    public String titulo() {
        return "Formato de curso inválido";
    }

    @Override
    public Map<String, String> errores() {
        return errores;
    }
}
