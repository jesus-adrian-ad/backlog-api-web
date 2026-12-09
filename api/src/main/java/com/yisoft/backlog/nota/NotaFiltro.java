package com.yisoft.backlog.nota;

/**
 * Criterios de búsqueda de notas; los nulos no filtran. {@code texto} busca en el título y el contenido.
 */
public record NotaFiltro(
        Long carpetaId,
        boolean incluirSubcarpetas,
        boolean soloFijadas,
        String texto,
        Long proyectoId,
        Long itemId,
        Long leccionId) {
}
