package com.yisoft.backlog.proyecto;

/**
 * Representación de un proyecto.
 */
public record ProyectoResponse(Long id, Long espacioId, String nombre, String descripcion, boolean archivado) {
}
