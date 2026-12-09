package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Ruta con todos sus cursos como nodos del mapa.
 */
public record RutaResponse(
        Long id,
        String nombre,
        String descripcion,
        int avance,
        RitmoMeta meta,
        List<NodoRutaResponse> nodos) {
}
