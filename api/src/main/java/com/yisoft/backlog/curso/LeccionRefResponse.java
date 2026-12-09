package com.yisoft.backlog.curso;

/**
 * Referencia breve a una lección con su número dentro del curso.
 */
public record LeccionRefResponse(Long id, int numero, String titulo) {
}
