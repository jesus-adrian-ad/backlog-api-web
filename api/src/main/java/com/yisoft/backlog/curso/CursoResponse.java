package com.yisoft.backlog.curso;

import java.time.Instant;
import java.util.List;

/**
 * Detalle de un curso: datos del paquete importado, avance y meta, previos y cursos que desbloquea,
 * rutas donde aparece e índice de lecciones.
 */
public record CursoResponse(
        Long id,
        String slug,
        String titulo,
        String version,
        String descripcion,
        Instant importadoEn,
        int totalLecciones,
        int leccionesHechas,
        int avance,
        EstadoCurso estado,
        RitmoMeta meta,
        List<CursoRefResponse> previos,
        List<CursoRefResponse> desbloquea,
        List<RutaRefResponse> rutas,
        LeccionRefResponse siguiente,
        List<LeccionResumenResponse> lecciones) {
}
