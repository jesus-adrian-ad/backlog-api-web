package com.yisoft.backlog.dashboard;

/**
 * Resumen de un espacio activo: proyectos activos y número de ítems por estado.
 */
public record EspacioResumenResponse(
        Long id,
        String nombre,
        String color,
        long proyectos,
        long backlog,
        long enProgreso,
        long bloqueados,
        long hechos) {
}
