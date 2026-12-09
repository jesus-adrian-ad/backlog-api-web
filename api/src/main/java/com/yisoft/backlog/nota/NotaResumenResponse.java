package com.yisoft.backlog.nota;

import java.time.Instant;

/**
 * Nota para listas y resultados de búsqueda, con un extracto en texto plano en lugar del contenido.
 */
public record NotaResumenResponse(
        Long id,
        String titulo,
        String extracto,
        Long carpetaId,
        boolean fijada,
        VinculoResponse vinculo,
        Instant actualizadoEn) {
}
