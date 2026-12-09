package com.yisoft.backlog.nota;

import java.time.Instant;

/**
 * Nota completa con su contenido en Markdown.
 */
public record NotaResponse(
        Long id,
        String titulo,
        String contenido,
        Long carpetaId,
        boolean fijada,
        VinculoResponse vinculo,
        Instant creadoEn,
        Instant actualizadoEn) {
}
