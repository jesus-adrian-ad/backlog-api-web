package com.yisoft.backlog.espacio;

/**
 * Representación de un espacio.
 */
public record EspacioResponse(Long id, String nombre, String color, int orden, boolean archivado) {
}
