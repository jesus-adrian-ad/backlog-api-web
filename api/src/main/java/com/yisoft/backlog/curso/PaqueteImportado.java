package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Contenido de un .zip importado: uno o varios cursos y, si el paquete trae {@code ruta.md}, la ruta que los agrupa.
 */
public record PaqueteImportado(RutaImportada ruta, List<CursoImportado> cursos) {
}
