package com.yisoft.backlog.item;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

/**
 * Datos para crear un ítem dentro de un proyecto. El estado inicial siempre es Backlog.
 */
public record ItemRequest(
        @NotBlank @Size(max = 200) String titulo,
        @Size(max = 5000) String descripcion,
        @NotNull TipoItem tipo,
        @NotNull PrioridadItem prioridad,
        @DecimalMin("0.0") @Digits(integer = 4, fraction = 2) BigDecimal estimacionHoras,
        LocalDate fechaCompromiso,
        Set<Long> etiquetaIds) {
}
