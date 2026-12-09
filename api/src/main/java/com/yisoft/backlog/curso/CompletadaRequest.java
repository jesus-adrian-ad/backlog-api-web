package com.yisoft.backlog.curso;

import jakarta.validation.constraints.NotNull;

/**
 * Marca o desmarca una lección como completada.
 */
public record CompletadaRequest(@NotNull Boolean completada) {
}
