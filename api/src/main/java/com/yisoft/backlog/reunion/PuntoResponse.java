package com.yisoft.backlog.reunion;

/**
 * Punto de una sección con su estado, su nivel de sangría y, si se traspasó, la reunión a la que pasó.
 */
public record PuntoResponse(Long id, String texto, boolean hecho, int nivel, Long traspasadoId,
        String traspasadoTitulo) {
}
