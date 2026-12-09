package com.yisoft.backlog.curso;

/**
 * Un curso del paquete importado, como quedó en el catálogo, y qué cambió en él.
 */
public record CursoImportadoResponse(CursoResumenResponse curso, ResumenImportacion cambios) {
}
