package com.yisoft.backlog.item;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Regla de justificación en cambios de estado: avanzar no la pide; regresar o bloquear sí.
 */
class EstadoItemTest {

    @ParameterizedTest(name = "{0} -> {1} requiere justificación: {2}")
    @CsvSource({
            "BACKLOG, EN_PROGRESO, false",
            "BACKLOG, HECHO, false",
            "EN_PROGRESO, HECHO, false",
            "BLOQUEADO, EN_PROGRESO, false",
            "BLOQUEADO, HECHO, false",
            "BACKLOG, BLOQUEADO, true",
            "EN_PROGRESO, BLOQUEADO, true",
            "HECHO, BLOQUEADO, true",
            "EN_PROGRESO, BACKLOG, true",
            "BLOQUEADO, BACKLOG, true",
            "HECHO, EN_PROGRESO, true",
            "HECHO, BACKLOG, true"
    })
    void requiereJustificacionSoloAlRegresarOBloquear(EstadoItem origen, EstadoItem destino, boolean esperado) {
        assertThat(origen.requiereJustificacionHacia(destino)).isEqualTo(esperado);
    }
}
