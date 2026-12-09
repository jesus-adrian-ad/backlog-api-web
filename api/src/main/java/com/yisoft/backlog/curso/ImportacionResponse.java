package com.yisoft.backlog.curso;

/**
 * Resultado de importar un paquete: el curso como quedó y qué cambió.
 */
public record ImportacionResponse(CursoResumenResponse curso, ResumenImportacion cambios) {
}
