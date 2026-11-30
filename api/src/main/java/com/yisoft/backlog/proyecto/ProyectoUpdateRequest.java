package com.yisoft.backlog.proyecto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Datos para editar un proyecto; permite moverlo a otro espacio.
 */
public record ProyectoUpdateRequest(
        @NotNull Long espacioId,
        @NotBlank @Size(max = 100) String nombre,
        @Size(max = 500) String descripcion) {
}
