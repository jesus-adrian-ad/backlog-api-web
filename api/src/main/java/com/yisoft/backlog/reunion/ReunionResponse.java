package com.yisoft.backlog.reunion;

import java.time.LocalDate;
import java.util.List;

/**
 * Reunión completa: un bloque por proyecto agregado, cada uno con todas sus secciones aunque estén vacías.
 */
public record ReunionResponse(
        Long id,
        TipoReunion tipo,
        String nombreTipo,
        String titulo,
        LocalDate fecha,
        int total,
        int hechos,
        List<BloqueResponse> bloques) {
}
