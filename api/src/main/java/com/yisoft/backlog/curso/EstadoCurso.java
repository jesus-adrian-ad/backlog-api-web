package com.yisoft.backlog.curso;

import java.util.Map;
import java.util.Objects;

/**
 * Estado de un curso en el mapa: completado, en curso, listo para empezar (sus previos importados están
 * completos) o pendiente (le falta algún previo). Los previos solo sugieren orden; no bloquean.
 */
public enum EstadoCurso {
    COMPLETADO,
    EN_CURSO,
    LISTO,
    PENDIENTE;

    static EstadoCurso de(Curso curso, Map<String, Curso> catalogo) {
        if (curso.estaCompleto()) {
            return COMPLETADO;
        }
        if (curso.leccionesHechas() > 0) {
            return EN_CURSO;
        }
        boolean previosCompletos = curso.getPrevios().stream()
                .map(catalogo::get)
                .filter(Objects::nonNull)
                .allMatch(Curso::estaCompleto);
        return previosCompletos ? LISTO : PENDIENTE;
    }
}
