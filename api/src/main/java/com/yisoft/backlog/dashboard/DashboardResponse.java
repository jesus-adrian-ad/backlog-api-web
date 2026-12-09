package com.yisoft.backlog.dashboard;

import com.yisoft.backlog.item.ItemResumenResponse;
import java.util.List;

/**
 * Datos de la pantalla de inicio.
 */
public record DashboardResponse(
        TotalesResponse totales,
        List<EspacioResumenResponse> espacios,
        List<ProyectoAvanceResponse> proyectos,
        List<ItemResumenResponse> proximos,
        List<ItemResumenResponse> bloqueados) {
}
