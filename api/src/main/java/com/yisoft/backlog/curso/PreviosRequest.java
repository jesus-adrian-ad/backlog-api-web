package com.yisoft.backlog.curso;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Cursos del catálogo que se sugiere terminar antes de este.
 */
public record PreviosRequest(@NotNull List<Long> cursoIds) {
}
