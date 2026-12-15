package com.yisoft.backlog.reunion;

import jakarta.validation.constraints.NotNull;

/**
 * Proyecto del backlog que se agrega como bloque de una reunión.
 */
public record ProyectoReunionRequest(@NotNull Long proyectoId) {
}
