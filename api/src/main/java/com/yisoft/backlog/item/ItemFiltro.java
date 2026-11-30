package com.yisoft.backlog.item;

import java.util.Set;

/**
 * Criterios de búsqueda de ítems; los nulos o vacíos no filtran.
 */
public record ItemFiltro(
        Long espacioId,
        Long proyectoId,
        Set<EstadoItem> estados,
        PrioridadItem prioridad,
        TipoItem tipo,
        Long etiquetaId,
        String texto,
        boolean incluirArchivados,
        OrdenItems orden) {

    public ItemFiltro conProyecto(Long proyectoId) {
        return new ItemFiltro(espacioId, proyectoId, estados, prioridad, tipo, etiquetaId, texto, incluirArchivados,
                orden);
    }
}
