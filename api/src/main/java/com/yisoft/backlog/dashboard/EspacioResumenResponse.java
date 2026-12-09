package com.yisoft.backlog.dashboard;

/**
 * Resumen de un espacio activo: proyectos activos, número de ítems por estado y avance promedio de sus ítems.
 */
public record EspacioResumenResponse(
        Long id,
        String nombre,
        String color,
        long proyectos,
        long backlog,
        long enProgreso,
        long bloqueados,
        long hechos,
        int avance) {
}
