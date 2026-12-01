package com.yisoft.backlog.item;

import java.time.LocalDate;
import java.util.Set;

/**
 * Criterios de búsqueda de ítems; los nulos o vacíos no filtran. {@code hechoDesde} limita a los ítems
 * que llegaron a Hecho desde el inicio de ese día.
 */
public record ItemFiltro(
        Long espacioId,
        Long proyectoId,
        Set<EstadoItem> estados,
        PrioridadItem prioridad,
        TipoItem tipo,
        Long etiquetaId,
        String texto,
        LocalDate hechoDesde,
        boolean incluirArchivados,
        OrdenItems orden) {

    public ItemFiltro conProyecto(Long proyectoId) {
        return new ItemFiltro(espacioId, proyectoId, estados, prioridad, tipo, etiquetaId, texto, hechoDesde,
                incluirArchivados, orden);
    }
}
