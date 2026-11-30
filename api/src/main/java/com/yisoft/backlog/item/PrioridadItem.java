package com.yisoft.backlog.item;

/**
 * Prioridad de un ítem; {@code peso} permite ordenar de mayor a menor urgencia.
 */
public enum PrioridadItem {
    ALTA(0),
    MEDIA(1),
    BAJA(2);

    private final int peso;

    PrioridadItem(int peso) {
        this.peso = peso;
    }

    public int peso() {
        return peso;
    }
}
