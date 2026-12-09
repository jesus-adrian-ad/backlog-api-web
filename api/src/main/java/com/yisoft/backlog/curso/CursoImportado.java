package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Curso leído de un paquete .zip: identificador estable, metadatos, cursos previos sugeridos y lecciones en orden.
 */
public record CursoImportado(
        String slug,
        String titulo,
        String version,
        String descripcion,
        List<String> previos,
        List<LeccionImportada> lecciones) {
}
