package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Curso dentro del mapa de una ruta: avance, estado, previos y cursos que desbloquea dentro de la misma ruta,
 * previos sin completar (de todo el catálogo), meta y otras rutas donde aparece.
 */
public record NodoRutaResponse(
        Long id,
        String titulo,
        int totalLecciones,
        int leccionesHechas,
        int avance,
        EstadoCurso estado,
        List<Long> previos,
        List<Long> desbloquea,
        List<String> faltan,
        RitmoMeta meta,
        LeccionRefResponse siguiente,
        List<String> otrasRutas) {
}
