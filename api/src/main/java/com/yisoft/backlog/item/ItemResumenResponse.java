package com.yisoft.backlog.item;

import com.yisoft.backlog.etiqueta.EtiquetaResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Datos de un ítem para listas, tableros y dashboard. {@code motivoEstado} es la justificación
 * del último cambio de estado cuando lo llevó a su estado actual; {@code hechoEn} solo existe en ítems hechos.
 */
public record ItemResumenResponse(
        Long id,
        Long proyectoId,
        String proyectoNombre,
        Long espacioId,
        String espacioNombre,
        String espacioColor,
        String titulo,
        TipoItem tipo,
        EstadoItem estado,
        PrioridadItem prioridad,
        BigDecimal estimacionHoras,
        LocalDate fechaCompromiso,
        boolean vencido,
        Instant hechoEn,
        int avance,
        boolean avanceAjustado,
        List<EtiquetaResponse> etiquetas,
        int checklistHechos,
        int checklistTotal,
        String motivoEstado,
        boolean archivado) {
}
