package com.yisoft.backlog.curso;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Ritmo necesario para llegar a una meta: días que faltan, lecciones pendientes y cuántas tocan por semana
 * (al menos una semana de plazo). {@code vencida} indica que la fecha pasó con lecciones pendientes.
 */
public record RitmoMeta(LocalDate meta, long diasRestantes, int leccionesRestantes, int leccionesPorSemana,
        boolean vencida) {

    static RitmoMeta de(LocalDate meta, int leccionesRestantes, LocalDate hoy) {
        if (meta == null) {
            return null;
        }
        long dias = ChronoUnit.DAYS.between(hoy, meta);
        long semanas = Math.max(1, (dias + 6) / 7);
        int porSemana = (int) Math.ceil(leccionesRestantes / (double) semanas);
        return new RitmoMeta(meta, dias, leccionesRestantes, porSemana, dias < 0 && leccionesRestantes > 0);
    }
}
