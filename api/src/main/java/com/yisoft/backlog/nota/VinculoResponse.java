package com.yisoft.backlog.nota;

/**
 * Vínculo de una nota: el proyecto o ítem, su título y el contexto (espacio, o espacio y proyecto).
 */
public record VinculoResponse(TipoVinculo tipo, Long id, String titulo, String contexto) {
}
