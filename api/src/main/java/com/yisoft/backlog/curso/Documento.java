package com.yisoft.backlog.curso;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Archivo Markdown con encabezado de metadatos entre líneas {@code ---}: pares {@code clave: valor},
 * con listas en la forma {@code [a, b]}. Conserva en qué línea del archivo empieza el cuerpo para reportar errores.
 */
record Documento(Map<String, String> metadatos, List<String> cuerpo, int lineaInicioCuerpo) {

    private static final String DELIMITADOR = "---";

    static Documento leer(String archivo, String texto, ErroresFormato errores) {
        List<String> lineas = texto.replace("\r\n", "\n").replace('\r', '\n').lines().toList();
        if (lineas.isEmpty() || !lineas.getFirst().strip().equals(DELIMITADOR)) {
            errores.agregar(archivo, 1, "Debe empezar con el encabezado de metadatos entre líneas ---");
            return new Documento(Map.of(), lineas, 1);
        }
        Map<String, String> metadatos = new LinkedHashMap<>();
        for (int indice = 1; indice < lineas.size(); indice++) {
            String linea = lineas.get(indice).strip();
            if (linea.equals(DELIMITADOR)) {
                return new Documento(metadatos, lineas.subList(indice + 1, lineas.size()), indice + 2);
            }
            if (linea.isEmpty()) {
                continue;
            }
            int separador = linea.indexOf(':');
            if (separador <= 0) {
                errores.agregar(archivo, indice + 1, "Se esperaba «clave: valor»");
                continue;
            }
            metadatos.put(linea.substring(0, separador).strip().toLowerCase(), sinComillas(linea.substring(separador + 1).strip()));
        }
        errores.agregar(archivo, 1, "Falta la línea --- que cierra el encabezado de metadatos");
        return new Documento(metadatos, List.of(), lineas.size() + 1);
    }

    String texto(String clave) {
        String valor = metadatos.get(clave);
        return valor == null || valor.isBlank() ? null : valor;
    }

    List<String> lista(String clave) {
        String valor = texto(clave);
        if (valor == null) {
            return List.of();
        }
        String contenido = valor.startsWith("[") && valor.endsWith("]") ? valor.substring(1, valor.length() - 1) : valor;
        return Arrays.stream(contenido.split(","))
                .map(String::strip)
                .map(Documento::sinComillas)
                .filter(elemento -> !elemento.isEmpty())
                .toList();
    }

    String cuerpoComoTexto() {
        return String.join("\n", cuerpo).strip();
    }

    private static String sinComillas(String valor) {
        if (valor.length() >= 2 && (valor.startsWith("\"") && valor.endsWith("\"") || valor.startsWith("'") && valor.endsWith("'"))) {
            return valor.substring(1, valor.length() - 1);
        }
        return valor;
    }
}
