package com.yisoft.backlog.dashboard;

/**
 * Avance promedio de un proyecto activo con ítems; los ítems en Hecho cuentan como 100%.
 */
public record ProyectoAvanceResponse(
        Long id,
        String nombre,
        Long espacioId,
        String espacioNombre,
        String espacioColor,
        int avance,
        long items,
        long hechos) {
}
