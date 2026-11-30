package com.yisoft.backlog.item;

/**
 * Número de ítems activos de un espacio en un estado.
 */
public record ConteoEstado(Long espacioId, EstadoItem estado, long total) {
}
