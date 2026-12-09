package com.yisoft.backlog.curso;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;

/**
 * Formato de intercambio de cursos propios: un .zip con {@code curso.md} y {@code lecciones/*.md}
 * (cada uno con encabezado de metadatos), donde la sección {@code ## Repaso} de una lección contiene bloques
 * {@code :::pregunta}, {@code :::tarjeta}, {@code :::caso}, {@code :::ejercicio} y {@code :::autoevaluable}.
 * Valida todo el paquete y reporta los errores por archivo y línea; también genera el .zip para exportar.
 */
@Component
public class FormatoCurso {

    static final String ARCHIVO_CURSO = "curso.md";
    static final String CARPETA_LECCIONES = "lecciones/";
    static final String ENCABEZADO_REPASO = "## Repaso";
    static final int MAXIMO_ARCHIVOS = 500;
    static final int MAXIMO_BYTES_ARCHIVO = 2 * 1024 * 1024;
    static final int MAXIMO_BYTES_TOTAL = 20 * 1024 * 1024;
    private static final Pattern IDENTIFICADOR = Pattern.compile("[a-z0-9]+(-[a-z0-9]+)*");
    private static final Pattern OPCION = Pattern.compile("^- \\[([ xX])] (.+)$");
    private static final String CERCA = "```";
    private static final String BLOQUE = ":::";
    private static final String SEPARADOR = "---";

    public CursoImportado leer(byte[] zip) {
        Map<String, String> archivos = descomprimir(zip);
        ErroresFormato errores = new ErroresFormato();
        String raiz = raizComun(archivos.keySet());
        String textoCurso = archivos.get(raiz + ARCHIVO_CURSO);
        if (textoCurso == null) {
            errores.agregar(ARCHIVO_CURSO, "No se encontró curso.md en la raíz del paquete");
            errores.lanzarSiHay();
        }
        Documento curso = Documento.leer(ARCHIVO_CURSO, textoCurso, errores);
        String slug = identificador(curso, ARCHIVO_CURSO, errores);
        String titulo = obligatorio(curso, "titulo", 200, ARCHIVO_CURSO, errores);
        String version = obligatorio(curso, "version", 30, ARCHIVO_CURSO, errores);
        List<String> previos = curso.lista("previos");
        previos.stream().filter(previo -> !IDENTIFICADOR.matcher(previo).matches())
                .forEach(previo -> errores.agregar(ARCHIVO_CURSO, "Previo con identificador inválido: " + previo));
        List<LeccionImportada> lecciones = leerLecciones(archivos, raiz, errores);
        errores.lanzarSiHay();
        return new CursoImportado(slug, titulo, version, curso.cuerpoComoTexto(), previos, lecciones);
    }

    public List<ElementoRepaso> repaso(String markdown) {
        ErroresFormato errores = new ErroresFormato();
        List<ElementoRepaso> elementos = interpretarRepaso("repaso", markdown.lines().toList(), 1, errores);
        errores.lanzarSiHay();
        return elementos;
    }

    public byte[] escribir(CursoImportado curso) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
            agregar(zip, ARCHIVO_CURSO, encabezado(Map.of(
                    "id", curso.slug(),
                    "titulo", curso.titulo(),
                    "version", curso.version(),
                    "previos", "[" + String.join(", ", curso.previos()) + "]"), List.of("id", "titulo", "version", "previos"))
                    + curso.descripcion() + "\n");
            int numero = 1;
            for (LeccionImportada leccion : curso.lecciones()) {
                Map<String, String> metadatos = new TreeMap<>();
                metadatos.put("id", leccion.slug());
                metadatos.put("titulo", leccion.titulo());
                if (leccion.seccion() != null) {
                    metadatos.put("seccion", leccion.seccion());
                }
                if (leccion.minutos() != null) {
                    metadatos.put("minutos", leccion.minutos().toString());
                }
                String cuerpo = leccion.contenido()
                        + (leccion.repaso().isBlank() ? "" : "\n\n" + ENCABEZADO_REPASO + "\n\n" + leccion.repaso());
                agregar(zip, CARPETA_LECCIONES + "%02d-%s.md".formatted(numero++, leccion.slug()),
                        encabezado(metadatos, List.of("id", "titulo", "seccion", "minutos")) + cuerpo + "\n");
            }
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo generar el paquete del curso", excepcion);
        }
        return salida.toByteArray();
    }

    private List<LeccionImportada> leerLecciones(Map<String, String> archivos, String raiz, ErroresFormato errores) {
        List<LeccionImportada> lecciones = new ArrayList<>();
        Set<String> identificadores = new HashSet<>();
        archivos.entrySet().stream()
                .filter(archivo -> archivo.getKey().startsWith(raiz + CARPETA_LECCIONES) && archivo.getKey().endsWith(".md"))
                .forEach(archivo -> {
                    String nombre = archivo.getKey().substring(raiz.length());
                    Documento documento = Documento.leer(nombre, archivo.getValue(), errores);
                    String slug = identificador(documento, nombre, errores);
                    if (slug != null && !identificadores.add(slug)) {
                        errores.agregar(nombre, "El id «" + slug + "» ya lo usa otra lección");
                    }
                    lecciones.add(leccion(nombre, documento, slug, errores));
                });
        if (lecciones.isEmpty()) {
            errores.agregar(CARPETA_LECCIONES, "El curso debe tener al menos una lección en la carpeta lecciones/");
        }
        return lecciones;
    }

    private LeccionImportada leccion(String nombre, Documento documento, String slug, ErroresFormato errores) {
        String titulo = obligatorio(documento, "titulo", 200, nombre, errores);
        String seccion = documento.texto("seccion");
        if (seccion != null && seccion.length() > 120) {
            errores.agregar(nombre, "La sección no puede pasar de 120 caracteres");
        }
        Integer minutos = null;
        if (documento.texto("minutos") != null) {
            try {
                minutos = Integer.valueOf(documento.texto("minutos"));
            } catch (NumberFormatException excepcion) {
                errores.agregar(nombre, "«minutos» debe ser un número entero");
            }
        }
        List<String> cuerpo = documento.cuerpo();
        int inicioRepaso = indiceRepaso(cuerpo);
        String contenido = String.join("\n", inicioRepaso < 0 ? cuerpo : cuerpo.subList(0, inicioRepaso)).strip();
        if (contenido.isEmpty()) {
            errores.agregar(nombre, documento.lineaInicioCuerpo(), "La lección no tiene contenido");
        }
        String repaso = "";
        if (inicioRepaso >= 0) {
            List<String> lineasRepaso = cuerpo.subList(inicioRepaso + 1, cuerpo.size());
            interpretarRepaso(nombre, lineasRepaso, documento.lineaInicioCuerpo() + inicioRepaso + 1, errores);
            repaso = String.join("\n", lineasRepaso).strip();
        }
        return new LeccionImportada(slug, titulo, seccion, minutos, contenido, repaso);
    }

    private static int indiceRepaso(List<String> lineas) {
        boolean enCodigo = false;
        for (int indice = 0; indice < lineas.size(); indice++) {
            String linea = lineas.get(indice).strip();
            if (linea.startsWith(CERCA)) {
                enCodigo = !enCodigo;
            } else if (!enCodigo && linea.equals(ENCABEZADO_REPASO)) {
                return indice;
            }
        }
        return -1;
    }

    private List<ElementoRepaso> interpretarRepaso(String archivo, List<String> lineas, int primeraLinea,
            ErroresFormato errores) {
        List<ElementoRepaso> elementos = new ArrayList<>();
        int indice = 0;
        while (indice < lineas.size()) {
            String linea = lineas.get(indice).strip();
            int numeroLinea = primeraLinea + indice;
            if (linea.isEmpty()) {
                indice++;
                continue;
            }
            if (!linea.startsWith(BLOQUE) || linea.equals(BLOQUE)) {
                errores.agregar(archivo, numeroLinea, "Se esperaba un bloque :::pregunta, :::tarjeta, :::caso, :::ejercicio o :::autoevaluable");
                indice++;
                continue;
            }
            TipoRepaso tipo = tipo(linea.substring(BLOQUE.length()).strip(), archivo, numeroLinea, errores);
            int fin = cierre(lineas, indice + 1);
            if (fin < 0) {
                errores.agregar(archivo, numeroLinea, "El bloque no se cierra con :::");
                break;
            }
            if (tipo != null) {
                ElementoRepaso elemento = elemento(tipo, lineas.subList(indice + 1, fin), archivo, numeroLinea, errores);
                if (elemento != null) {
                    elementos.add(elemento);
                }
            }
            indice = fin + 1;
        }
        return elementos;
    }

    private static int cierre(List<String> lineas, int desde) {
        boolean enCodigo = false;
        for (int indice = desde; indice < lineas.size(); indice++) {
            String linea = lineas.get(indice).strip();
            if (linea.startsWith(CERCA)) {
                enCodigo = !enCodigo;
            } else if (!enCodigo && linea.equals(BLOQUE)) {
                return indice;
            }
        }
        return -1;
    }

    private static TipoRepaso tipo(String nombre, String archivo, int linea, ErroresFormato errores) {
        try {
            return TipoRepaso.valueOf(nombre.toUpperCase());
        } catch (IllegalArgumentException excepcion) {
            errores.agregar(archivo, linea, "Tipo de repaso desconocido: «" + nombre + "»");
            return null;
        }
    }

    private static ElementoRepaso elemento(TipoRepaso tipo, List<String> lineas, String archivo, int linea,
            ErroresFormato errores) {
        return switch (tipo) {
            case PREGUNTA -> pregunta(lineas, archivo, linea, errores);
            case TARJETA, CASO -> dosCaras(tipo, lineas, archivo, linea, errores);
            case EJERCICIO -> ejercicio(lineas, archivo, linea, errores);
            case AUTOEVALUABLE -> autoevaluable(lineas, archivo, linea, errores);
        };
    }

    private static ElementoRepaso pregunta(List<String> lineas, String archivo, int linea, ErroresFormato errores) {
        List<String> enunciado = new ArrayList<>();
        List<String> explicacion = new ArrayList<>();
        List<OpcionRepaso> opciones = new ArrayList<>();
        for (String texto : lineas) {
            String limpia = texto.strip();
            var opcion = OPCION.matcher(limpia);
            if (opcion.matches()) {
                opciones.add(new OpcionRepaso(opcion.group(2).strip(), !opcion.group(1).isBlank()));
            } else if (limpia.startsWith(">")) {
                explicacion.add(limpia.substring(1).strip());
            } else if (opciones.isEmpty()) {
                enunciado.add(texto);
            } else if (!limpia.isEmpty()) {
                errores.agregar(archivo, linea, "En una pregunta, después de las opciones solo va la explicación con >");
                return null;
            }
        }
        String pregunta = String.join("\n", enunciado).strip();
        long correctas = opciones.stream().filter(OpcionRepaso::correcta).count();
        if (pregunta.isEmpty()) {
            errores.agregar(archivo, linea, "La pregunta no tiene enunciado");
        }
        if (opciones.size() < 2 || correctas != 1) {
            errores.agregar(archivo, linea, "La pregunta necesita al menos 2 opciones «- [ ]» y exactamente una correcta «- [x]»");
            return null;
        }
        return new ElementoRepaso(TipoRepaso.PREGUNTA, pregunta, List.copyOf(opciones),
                String.join(" ", explicacion).strip(), null, null);
    }

    private static ElementoRepaso dosCaras(TipoRepaso tipo, List<String> lineas, String archivo, int linea,
            ErroresFormato errores) {
        int separador = lineas.stream().map(String::strip).toList().indexOf(SEPARADOR);
        String nombre = tipo == TipoRepaso.TARJETA ? "La tarjeta" : "El caso";
        if (separador < 0) {
            errores.agregar(archivo, linea, nombre + " necesita una línea --- entre "
                    + (tipo == TipoRepaso.TARJETA ? "el frente y el reverso" : "el escenario y la respuesta sugerida"));
            return null;
        }
        String frente = String.join("\n", lineas.subList(0, separador)).strip();
        String reverso = String.join("\n", lineas.subList(separador + 1, lineas.size())).strip();
        if (frente.isEmpty() || reverso.isEmpty()) {
            errores.agregar(archivo, linea, nombre + " debe tener texto antes y después de ---");
            return null;
        }
        return new ElementoRepaso(tipo, frente, List.of(), null, reverso, null);
    }

    private static ElementoRepaso ejercicio(List<String> lineas, String archivo, int linea, ErroresFormato errores) {
        String enunciado = String.join("\n", lineas).strip();
        if (enunciado.isEmpty()) {
            errores.agregar(archivo, linea, "El ejercicio no tiene enunciado");
            return null;
        }
        return new ElementoRepaso(TipoRepaso.EJERCICIO, enunciado, List.of(), null, null, null);
    }

    private static ElementoRepaso autoevaluable(List<String> lineas, String archivo, int linea, ErroresFormato errores) {
        List<String> texto = new ArrayList<>();
        List<String> codigo = new ArrayList<>();
        boolean enCodigo = false;
        boolean hayCodigo = false;
        for (String actual : lineas) {
            String limpia = actual.strip();
            if (limpia.startsWith(CERCA)) {
                if (!enCodigo && hayCodigo) {
                    errores.agregar(archivo, linea, "El ejercicio autoevaluable debe tener un solo bloque ```java");
                    return null;
                }
                enCodigo = !enCodigo;
                hayCodigo = true;
            } else if (enCodigo) {
                codigo.add(actual);
            } else {
                texto.add(actual);
            }
        }
        if (!hayCodigo || codigo.stream().allMatch(String::isBlank)) {
            errores.agregar(archivo, linea, "El ejercicio autoevaluable necesita la clase en un bloque ```java");
            return null;
        }
        return new ElementoRepaso(TipoRepaso.AUTOEVALUABLE, String.join("\n", texto).strip(), List.of(), null, null,
                String.join("\n", codigo).stripTrailing());
    }

    private static String identificador(Documento documento, String archivo, ErroresFormato errores) {
        String id = documento.texto("id");
        if (id == null || id.length() > 80 || !IDENTIFICADOR.matcher(id).matches()) {
            errores.agregar(archivo, "«id» es obligatorio: minúsculas, números y guiones (p. ej. spring-boot-practica)");
            return null;
        }
        return id;
    }

    private static String obligatorio(Documento documento, String clave, int maximo, String archivo,
            ErroresFormato errores) {
        String valor = documento.texto(clave);
        if (valor == null) {
            errores.agregar(archivo, "«" + clave + "» es obligatorio");
        } else if (valor.length() > maximo) {
            errores.agregar(archivo, "«" + clave + "» no puede pasar de " + maximo + " caracteres");
        }
        return valor;
    }

    private static Map<String, String> descomprimir(byte[] zip) {
        Map<String, String> archivos = new TreeMap<>();
        ErroresFormato errores = new ErroresFormato();
        long total = 0;
        try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry actual = entrada.getNextEntry(); actual != null; actual = entrada.getNextEntry()) {
                String nombre = actual.getName().replace('\\', '/');
                if (actual.isDirectory() || nombre.startsWith("__MACOSX/") || nombre.endsWith(".DS_Store")) {
                    continue;
                }
                if (nombre.contains("..") || nombre.startsWith("/")) {
                    errores.agregar(nombre, "Ruta no permitida dentro del paquete");
                    continue;
                }
                if (archivos.size() >= MAXIMO_ARCHIVOS) {
                    errores.agregar("paquete", "El paquete no puede tener más de " + MAXIMO_ARCHIVOS + " archivos");
                    break;
                }
                byte[] bytes = entrada.readNBytes(MAXIMO_BYTES_ARCHIVO + 1);
                total += bytes.length;
                if (bytes.length > MAXIMO_BYTES_ARCHIVO || total > MAXIMO_BYTES_TOTAL) {
                    errores.agregar(nombre, "El contenido descomprimido es demasiado grande");
                    break;
                }
                if (nombre.endsWith(".md")) {
                    archivos.put(nombre, utf8(nombre, bytes, errores));
                }
            }
        } catch (IOException excepcion) {
            errores.agregar("paquete", "No es un archivo .zip válido");
        }
        if (archivos.isEmpty() && !errores.hayErrores()) {
            errores.agregar("paquete", "El .zip no contiene archivos .md");
        }
        errores.lanzarSiHay();
        return archivos;
    }

    private static String utf8(String nombre, byte[] bytes, ErroresFormato errores) {
        try {
            String texto = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
            return texto.startsWith("﻿") ? texto.substring(1) : texto;
        } catch (CharacterCodingException excepcion) {
            errores.agregar(nombre, "El archivo no está en UTF-8");
            return "";
        }
    }

    private static String raizComun(Set<String> nombres) {
        if (nombres.contains(ARCHIVO_CURSO)) {
            return "";
        }
        return nombres.stream()
                .filter(nombre -> nombre.endsWith("/" + ARCHIVO_CURSO) && nombre.indexOf('/') == nombre.length() - ARCHIVO_CURSO.length() - 1)
                .map(nombre -> nombre.substring(0, nombre.length() - ARCHIVO_CURSO.length()))
                .findFirst()
                .orElse("");
    }

    private static String encabezado(Map<String, String> metadatos, List<String> orden) {
        StringBuilder texto = new StringBuilder(SEPARADOR).append('\n');
        orden.stream().filter(metadatos::containsKey)
                .forEach(clave -> texto.append(clave).append(": ").append(metadatos.get(clave)).append('\n'));
        return texto.append(SEPARADOR).append("\n\n").toString();
    }

    private static void agregar(ZipOutputStream zip, String nombre, String contenido) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(contenido.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }
}
