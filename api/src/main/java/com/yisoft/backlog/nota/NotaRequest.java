package com.yisoft.backlog.nota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Contenido completo de una nota para crearla o guardarla (el guardado automático manda siempre todo).
 * Puede vincularse a un proyecto o a un ítem, pero no a ambos.
 */
public record NotaRequest(
        @NotBlank @Size(max = 200) String titulo,
        @NotNull @Size(max = 200_000) String contenido,
        Long carpetaId,
        Long proyectoId,
        Long itemId) {
}
