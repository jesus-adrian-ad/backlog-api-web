package com.yisoft.backlog.item;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cambios parciales a un punto del checklist; los campos nulos no se modifican.
 */
public record ChecklistUpdateRequest(
        @Size(min = 1, max = 200) @Pattern(regexp = ".*\\S.*", message = "no debe estar vacío") String texto,
        Boolean hecho) {
}
