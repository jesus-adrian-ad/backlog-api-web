package com.yisoft.backlog.nota;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear, renombrar o mover una carpeta; {@code padreId} nulo la deja en la raíz.
 */
public record CarpetaRequest(@NotBlank @Size(max = 100) String nombre, Long padreId) {
}
