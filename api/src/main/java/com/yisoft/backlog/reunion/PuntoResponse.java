package com.yisoft.backlog.reunion;

/**
 * Punto de una sección con su estado y su nivel de sangría.
 */
public record PuntoResponse(Long id, String texto, boolean hecho, int nivel) {
}
