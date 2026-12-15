package com.yisoft.backlog.reunion;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Alta de una reunión: su tipo y, opcionalmente, la fecha (por defecto hoy) y el título (por defecto el del tipo).
 */
public record ReunionRequest(@NotNull TipoReunion tipo, LocalDate fecha, @Size(max = 200) String titulo) {
}
