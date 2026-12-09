package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Un elemento de repaso ya interpretado. Según el tipo usa: {@code enunciado} (todos), {@code opciones}
 * y {@code explicacion} (pregunta), {@code respuesta} (reverso de la tarjeta o respuesta sugerida del caso),
 * {@code codigo} (clase Java del ejercicio autoevaluable), y {@code nivel} y {@code categoria} (ejercicios).
 */
public record ElementoRepaso(
        TipoRepaso tipo,
        String enunciado,
        List<OpcionRepaso> opciones,
        String explicacion,
        String respuesta,
        String codigo,
        NivelEjercicio nivel,
        CategoriaEjercicio categoria) {

    static ElementoRepaso simple(TipoRepaso tipo, String enunciado, List<OpcionRepaso> opciones, String explicacion,
            String respuesta) {
        return new ElementoRepaso(tipo, enunciado, opciones, explicacion, respuesta, null, null, null);
    }
}
