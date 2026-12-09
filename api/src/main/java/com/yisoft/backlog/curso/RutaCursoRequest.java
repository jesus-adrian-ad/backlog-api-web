package com.yisoft.backlog.curso;

import jakarta.validation.constraints.NotNull;

/**
 * Curso del catálogo que se agrega a una ruta.
 */
public record RutaCursoRequest(@NotNull Long cursoId) {
}
