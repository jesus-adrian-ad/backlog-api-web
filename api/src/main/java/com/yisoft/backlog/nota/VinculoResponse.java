package com.yisoft.backlog.nota;

/**
 * Vínculo de una nota: el proyecto, ítem o lección, su título y el contexto (espacio; espacio y proyecto; o curso).
 */
public record VinculoResponse(TipoVinculo tipo, Long id, String titulo, String contexto) {
}
