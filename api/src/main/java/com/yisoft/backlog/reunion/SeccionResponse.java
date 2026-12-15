package com.yisoft.backlog.reunion;

import java.util.List;

/**
 * Sección de la plantilla de una reunión con sus puntos en orden.
 */
public record SeccionResponse(String nombre, List<PuntoResponse> puntos) {
}
