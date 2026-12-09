package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Lección completa: contenido en Markdown, repaso interpretado, navegación (anterior y siguiente)
 * e índice del curso.
 */
public record LeccionResponse(
        Long id,
        Long cursoId,
        String cursoTitulo,
        String cursoVersion,
        int numero,
        int total,
        String titulo,
        String seccion,
        Integer minutos,
        String contenido,
        List<ElementoRepaso> repaso,
        boolean completada,
        Long anteriorId,
        Long siguienteId,
        List<LeccionResumenResponse> indice) {
}
