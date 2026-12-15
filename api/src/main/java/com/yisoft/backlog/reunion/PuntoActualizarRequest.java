package com.yisoft.backlog.reunion;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/**
 * Cambio parcial de un punto: solo se modifican los campos que llegan con valor.
 */
public record PuntoActualizarRequest(
        @Size(max = 500) String texto,
        Boolean hecho,
        @Min(0) @Max(2) Integer nivel) {
}
