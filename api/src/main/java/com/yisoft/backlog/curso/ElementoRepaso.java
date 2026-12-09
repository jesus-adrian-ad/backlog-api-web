package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Un elemento de repaso ya interpretado. Según el tipo usa: {@code enunciado} (todos), {@code opciones}
 * y {@code explicacion} (pregunta), {@code respuesta} (reverso de la tarjeta o respuesta sugerida del caso)
 * y {@code codigo} (clase Java del ejercicio autoevaluable).
 */
public record ElementoRepaso(
        TipoRepaso tipo,
        String enunciado,
        List<OpcionRepaso> opciones,
        String explicacion,
        String respuesta,
        String codigo) {
}
