package com.yisoft.backlog.reunion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Nuevo punto al final de la sección de un proyecto (sin proyecto si no se indica); el nivel de sangría va de 0 a 2 y por defecto es 0.
 */
public record PuntoRequest(
        Long proyectoId,
        @NotBlank @Size(max = 60) String seccion,
        @NotBlank @Size(max = 500) String texto,
        @Min(0) @Max(2) Integer nivel) {
}
