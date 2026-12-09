package com.yisoft.backlog.curso;

import java.time.Instant;
import java.util.List;

/**
 * Curso en el catálogo y en "continúa donde te quedaste": avance, estado, meta con su ritmo, rutas donde
 * aparece y siguiente lección pendiente.
 */
public record CursoResumenResponse(
        Long id,
        String slug,
        String titulo,
        String version,
        int totalLecciones,
        int leccionesHechas,
        int avance,
        EstadoCurso estado,
        RitmoMeta meta,
        List<RutaRefResponse> rutas,
        LeccionRefResponse siguiente,
        Instant ultimaActividad) {
}
