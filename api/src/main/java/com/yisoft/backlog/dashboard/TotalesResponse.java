package com.yisoft.backlog.dashboard;

/**
 * Totales globales de ítems activos: abiertos (no hechos), en progreso, bloqueados y vencidos.
 */
public record TotalesResponse(long abiertos, long enProgreso, long bloqueados, long vencidos) {
}
