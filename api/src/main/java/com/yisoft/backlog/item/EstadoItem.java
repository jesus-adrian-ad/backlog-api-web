package com.yisoft.backlog.item;

/**
 * Estados del flujo de un ítem. El {@code avance} ordena el flujo (Bloqueado comparte nivel con En progreso)
 * y define cuándo un cambio es un regreso que exige justificación.
 */
public enum EstadoItem {
    BACKLOG(0),
    EN_PROGRESO(1),
    BLOQUEADO(1),
    HECHO(2);

    private final int avance;

    EstadoItem(int avance) {
        this.avance = avance;
    }

    public boolean requiereJustificacionHacia(EstadoItem destino) {
        return destino == BLOQUEADO || destino.avance < this.avance;
    }
}
