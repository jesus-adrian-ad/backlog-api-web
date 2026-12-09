package com.yisoft.backlog.curso;

/**
 * Lección en el índice de un curso.
 */
public record LeccionResumenResponse(Long id, String slug, int numero, String titulo, String seccion, Integer minutos,
        boolean completada) {
}
