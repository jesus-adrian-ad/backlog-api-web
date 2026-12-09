package com.yisoft.backlog.curso;

/**
 * Ruta en listados: avance promedio de sus cursos, conteos y meta con su ritmo.
 */
public record RutaResumenResponse(
        Long id,
        String nombre,
        String descripcion,
        int avance,
        int cursos,
        int completados,
        int enCurso,
        RitmoMeta meta) {
}
