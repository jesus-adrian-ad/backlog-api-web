package com.yisoft.backlog.proyecto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear un proyecto dentro de un espacio.
 */
public record ProyectoRequest(
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 500) String descripcion) {
}
