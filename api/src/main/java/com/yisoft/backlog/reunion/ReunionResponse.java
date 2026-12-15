package com.yisoft.backlog.reunion;

import java.time.LocalDate;
import java.util.List;

/**
 * Reunión completa con todas las secciones de su plantilla, aunque estén vacías.
 */
public record ReunionResponse(
        Long id,
        TipoReunion tipo,
        String nombreTipo,
        String titulo,
        LocalDate fecha,
        int total,
        int hechos,
        List<SeccionResponse> secciones) {
}
