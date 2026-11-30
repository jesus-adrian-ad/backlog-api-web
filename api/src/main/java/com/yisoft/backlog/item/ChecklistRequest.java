package com.yisoft.backlog.item;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Texto de un nuevo punto del checklist.
 */
public record ChecklistRequest(@NotBlank @Size(max = 200) String texto) {
}
