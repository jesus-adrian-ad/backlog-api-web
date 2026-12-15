package com.yisoft.backlog.reunion;

/**
 * Resultado de traer los pendientes de la reunión anterior: cuántos se copiaron, de cuál venían y la reunión actualizada.
 */
public record TraspasoResponse(int traidos, String origen, ReunionResponse reunion) {
}
