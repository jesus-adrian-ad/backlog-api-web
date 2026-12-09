package com.yisoft.backlog.item;

import com.yisoft.backlog.etiqueta.EtiquetaResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Detalle completo de un ítem, con su checklist.
 */
public record ItemResponse(
        Long id,
        Long proyectoId,
        String proyectoNombre,
        Long espacioId,
        String espacioNombre,
        String espacioColor,
        String titulo,
        String descripcion,
        TipoItem tipo,
        EstadoItem estado,
        PrioridadItem prioridad,
        BigDecimal estimacionHoras,
        LocalDate fechaCompromiso,
        boolean vencido,
        Instant hechoEn,
        int avance,
        boolean avanceAjustado,
        int avanceChecklist,
        List<EtiquetaResponse> etiquetas,
        List<ChecklistItemResponse> checklist,
        boolean archivado,
        Instant creadoEn,
        Instant actualizadoEn) {
}
