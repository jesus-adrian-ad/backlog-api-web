package com.yisoft.backlog.reunion;

import java.util.List;

/**
 * Bloque de una reunión: un proyecto del backlog con sus secciones; sin proyecto agrupa los puntos sin asignar.
 */
public record BloqueResponse(Long proyectoId, String proyecto, String espacio, List<SeccionResponse> secciones) {
}
