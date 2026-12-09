package com.yisoft.backlog.curso;

import java.time.LocalDate;

/**
 * Fecha meta de un curso; {@code null} la quita.
 */
public record MetaRequest(LocalDate meta) {
}
