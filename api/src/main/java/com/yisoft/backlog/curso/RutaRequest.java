package com.yisoft.backlog.curso;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Datos de una ruta; la meta es opcional.
 */
public record RutaRequest(
        @NotBlank @Size(max = 120) String nombre,
        @Size(max = 500) String descripcion,
        LocalDate meta) {
}
