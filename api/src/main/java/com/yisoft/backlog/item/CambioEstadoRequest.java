package com.yisoft.backlog.item;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Nuevo estado de un ítem y, si es un regreso o un bloqueo, la justificación obligatoria.
 */
public record CambioEstadoRequest(@NotNull EstadoItem estado, @Size(max = 2000) String justificacion) {
}
