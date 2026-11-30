package com.yisoft.backlog.espacio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear o editar un espacio; el color es hexadecimal de seis dígitos.
 */
public record EspacioRequest(
        @NotBlank @Size(max = 60) String nombre,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "debe ser un color hexadecimal, p. ej. #1B4965")
        String color) {
}
