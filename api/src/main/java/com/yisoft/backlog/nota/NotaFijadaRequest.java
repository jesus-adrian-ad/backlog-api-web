package com.yisoft.backlog.nota;

import jakarta.validation.constraints.NotNull;

/**
 * Marca o desmarca una nota como fijada.
 */
public record NotaFijadaRequest(@NotNull Boolean fijada) {
}
