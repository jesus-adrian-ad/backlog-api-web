package com.yisoft.backlog.item;

/**
 * Representación de un punto del checklist.
 */
public record ChecklistItemResponse(Long id, String texto, boolean hecho, int orden) {
}
