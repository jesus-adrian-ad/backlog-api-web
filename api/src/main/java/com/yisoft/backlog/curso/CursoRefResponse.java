package com.yisoft.backlog.curso;

/**
 * Referencia a otro curso (previo o siguiente); {@code id} es nulo si el curso previo aún no se importa.
 */
public record CursoRefResponse(Long id, String slug, String titulo, boolean completo) {
}
