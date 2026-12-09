package com.yisoft.backlog.nota;

/**
 * Carpeta con su padre y el número de notas que contiene directamente.
 */
public record CarpetaResponse(Long id, Long padreId, String nombre, long notas) {
}
