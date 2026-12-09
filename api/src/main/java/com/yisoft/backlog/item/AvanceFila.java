package com.yisoft.backlog.item;

/**
 * Datos mínimos de un ítem activo para calcular su avance en los promedios del dashboard.
 */
public record AvanceFila(
        Long proyectoId,
        Long espacioId,
        EstadoItem estado,
        Integer avanceManual,
        long totalChecklist,
        long hechosChecklist) {

    public int avance() {
        return Avance.calcular(estado, avanceManual, totalChecklist, hechosChecklist);
    }

    public boolean estaHecho() {
        return estado == EstadoItem.HECHO;
    }
}
