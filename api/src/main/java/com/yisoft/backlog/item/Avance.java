package com.yisoft.backlog.item;

/**
 * Regla del porcentaje de avance de un ítem: en Hecho vale 100; si hay un ajuste manual, manda ese valor;
 * si no, es la proporción del checklist marcada como hecha (0 cuando no hay checklist).
 * El ajuste manual va de 0 a 100 en pasos de {@value #PASO}.
 */
public final class Avance {

    public static final int PASO = 5;
    public static final int COMPLETO = 100;

    private Avance() {
    }

    public static int calcular(EstadoItem estado, Integer manual, long totalChecklist, long hechosChecklist) {
        if (estado == EstadoItem.HECHO) {
            return COMPLETO;
        }
        if (manual != null) {
            return manual;
        }
        return delChecklist(totalChecklist, hechosChecklist);
    }

    public static int delChecklist(long totalChecklist, long hechosChecklist) {
        if (totalChecklist == 0) {
            return 0;
        }
        return (int) Math.round(hechosChecklist * 100.0 / totalChecklist);
    }

    public static int promedio(long suma, long cantidad) {
        return cantidad == 0 ? 0 : (int) Math.round((double) suma / cantidad);
    }

    static boolean esAjusteValido(int valor) {
        return valor >= 0 && valor <= COMPLETO && valor % PASO == 0;
    }
}
