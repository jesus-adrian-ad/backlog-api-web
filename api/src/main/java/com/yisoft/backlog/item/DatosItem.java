package com.yisoft.backlog.item;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Campos editables de un ítem ya normalizados, comunes a la creación y la edición.
 */
record DatosItem(String titulo, String descripcion, TipoItem tipo, PrioridadItem prioridad,
        BigDecimal estimacionHoras, LocalDate fechaCompromiso) {
}
