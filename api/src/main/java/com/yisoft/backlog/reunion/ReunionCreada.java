package com.yisoft.backlog.reunion;

/**
 * Resultado de pedir una reunión: la reunión y si se creó ahora o ya existía (daily del día, weekly de la semana).
 */
public record ReunionCreada(ReunionResponse reunion, boolean nueva) {
}
