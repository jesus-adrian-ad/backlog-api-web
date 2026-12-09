package com.yisoft.backlog.curso;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Acumula los errores de formato de un paquete de curso con su ubicación ({@code archivo:línea}),
 * para reportarlos todos juntos en lugar de detenerse en el primero. Guarda como máximo {@value #MAXIMO}.
 */
final class ErroresFormato {

    static final int MAXIMO = 50;

    private final Map<String, String> errores = new LinkedHashMap<>();

    void agregar(String archivo, int linea, String mensaje) {
        agregar(linea > 0 ? archivo + ":" + linea : archivo, mensaje);
    }

    void agregar(String ubicacion, String mensaje) {
        if (errores.size() >= MAXIMO) {
            return;
        }
        String clave = ubicacion;
        for (int repeticion = 2; errores.containsKey(clave); repeticion++) {
            clave = ubicacion + " (" + repeticion + ")";
        }
        errores.put(clave, mensaje);
    }

    boolean hayErrores() {
        return !errores.isEmpty();
    }

    void lanzarSiHay() {
        if (hayErrores()) {
            throw new FormatoCursoInvalidoException(errores);
        }
    }
}
