package com.yisoft.backlog.nota;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Utilidades de texto para notas en Markdown: extracto legible para listas, título al importar,
 * encabezado al exportar y nombres de archivo seguros.
 */
final class NotaMarkdown {

    static final int LARGO_EXTRACTO = 140;
    private static final int LARGO_NOMBRE_ARCHIVO = 100;
    private static final Pattern MARCAS = Pattern.compile("(?m)^\\s{0,3}(#{1,6}\\s+|>\\s?|[-*+]\\s+\\[[ xX]]\\s+|[-*+]\\s+|\\d+\\.\\s+)");
    private static final Pattern ENFASIS = Pattern.compile("[*_`~]+|```[a-z]*");
    private static final Pattern ENLACE = Pattern.compile("!?\\[([^]]*)]\\([^)]*\\)");
    private static final Pattern NO_PERMITIDOS_ARCHIVO = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]+");
    private static final Pattern ESPACIOS = Pattern.compile("\\s+");

    private NotaMarkdown() {
    }

    static String extracto(String titulo, String contenido) {
        String cuerpo = quitarEncabezadoDeTitulo(titulo, contenido);
        String plano = ENFASIS.matcher(ENLACE.matcher(MARCAS.matcher(cuerpo).replaceAll("")).replaceAll("$1"))
                .replaceAll("");
        String compacto = ESPACIOS.matcher(plano).replaceAll(" ").strip();
        return compacto.length() <= LARGO_EXTRACTO ? compacto : compacto.substring(0, LARGO_EXTRACTO).strip() + "…";
    }

    static String conTitulo(String titulo, String contenido) {
        if (contenido.stripLeading().startsWith("# ")) {
            return contenido;
        }
        return "# " + titulo + "\n\n" + contenido;
    }

    static String tituloDeImportacion(String contenido, String nombreArchivo) {
        for (String linea : contenido.lines().toList()) {
            String limpia = linea.strip();
            if (limpia.startsWith("# ") && limpia.length() > 2) {
                return recortar(limpia.substring(2).strip(), 200);
            }
            if (!limpia.isEmpty()) {
                break;
            }
        }
        String base = nombreArchivo == null ? "" : nombreArchivo.replaceFirst("(?i)\\.(md|markdown|txt)$", "").strip();
        return base.isEmpty() ? "Nota importada" : recortar(base, 200);
    }

    static String nombreArchivo(String texto) {
        String limpio = ESPACIOS.matcher(NO_PERMITIDOS_ARCHIVO.matcher(texto).replaceAll("-")).replaceAll(" ").strip();
        limpio = limpio.replaceAll("^[.\\s-]+", "");
        return limpio.isEmpty() ? "nota" : recortar(limpio, LARGO_NOMBRE_ARCHIVO);
    }

    static boolean esExtensionPermitida(String nombreArchivo) {
        String nombre = nombreArchivo == null ? "" : nombreArchivo.toLowerCase(Locale.ROOT);
        return nombre.endsWith(".md") || nombre.endsWith(".markdown") || nombre.endsWith(".txt");
    }

    private static String quitarEncabezadoDeTitulo(String titulo, String contenido) {
        String inicio = contenido.stripLeading();
        String encabezado = "# " + titulo;
        if (inicio.startsWith(encabezado)) {
            return inicio.substring(encabezado.length());
        }
        return contenido;
    }

    private static String recortar(String texto, int largo) {
        return texto.length() <= largo ? texto : texto.substring(0, largo).strip();
    }
}
