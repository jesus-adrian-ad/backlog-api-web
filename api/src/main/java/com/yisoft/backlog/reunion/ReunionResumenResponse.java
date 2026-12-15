package com.yisoft.backlog.reunion;

import java.time.LocalDate;

/**
 * Reunión para listas: tipo, título, fecha y avance de sus puntos.
 */
public record ReunionResumenResponse(
        Long id,
        TipoReunion tipo,
        String nombreTipo,
        String titulo,
        LocalDate fecha,
        int total,
        int hechos) {
}
