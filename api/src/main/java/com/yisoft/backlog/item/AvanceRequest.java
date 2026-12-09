package com.yisoft.backlog.item;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Ajuste manual del avance (0 a 100, en pasos de 5); {@code null} regresa al cálculo automático por checklist.
 */
public record AvanceRequest(@Min(0) @Max(100) Integer manual) {
}
