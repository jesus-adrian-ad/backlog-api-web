package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Resultado de importar un paquete: la ruta creada o actualizada (null si el paquete no trae {@code ruta.md})
 * y cada curso importado con sus cambios.
 */
public record ImportacionResponse(RutaResumenResponse ruta, boolean rutaNueva, List<CursoImportadoResponse> cursos) {
}
