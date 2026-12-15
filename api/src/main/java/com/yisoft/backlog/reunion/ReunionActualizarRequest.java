package com.yisoft.backlog.reunion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Cambio del título y la fecha de una reunión existente.
 */
public record ReunionActualizarRequest(@NotBlank @Size(max = 200) String titulo, @NotNull LocalDate fecha) {
}
