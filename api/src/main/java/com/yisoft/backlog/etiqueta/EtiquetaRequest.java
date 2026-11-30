package com.yisoft.backlog.etiqueta;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear una etiqueta.
 */
public record EtiquetaRequest(
        @NotBlank @Size(max = 40) String nombre,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "debe ser un color hexadecimal, p. ej. #1B4965")
        String color) {
}
