package com.yisoft.backlog.comentario;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Nuevo comentario de un ítem; {@code stopper} lo marca como impedimento.
 */
public record ComentarioRequest(@NotBlank @Size(max = 2000) String texto, Boolean stopper) {

    public boolean esStopper() {
        return Boolean.TRUE.equals(stopper);
    }
}
