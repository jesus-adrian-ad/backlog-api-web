package com.yisoft.backlog.curso;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Arma y lee paquetes .zip de cursos en memoria para las pruebas.
 */
final class PaqueteDePrueba {

    static final String REPASO_COMPLETO = """
            ## Repaso

            :::pregunta
            ¿Qué hace @ServiceConnection?
            - [ ] Crea un contenedor por prueba
            - [x] Conecta Spring al contenedor sin escribir la URL
            > Spring toma host, puerto y credenciales del contenedor.
            :::

            :::tarjeta
            ¿Por qué compartir el contenedor?
            ---
            Porque arrancarlo es lento.
            :::

            :::caso
            Las pruebas fallan al azar en el pipeline.
            ---
            Cada prueba crea sus propios datos.
            :::

            :::ejercicio
            Escribe una prueba que verifique la restricción CHECK.
            ```java
            /**
             * Caso esperado: DataIntegrityViolationException.
             */
            class EstadoInvalidoIT {
            }
            ```
            :::

            :::autoevaluable
            Completa el método y ejecuta el main.
            ```java
            /**
             * Devuelve la base con un sufijo hexadecimal de 8 caracteres.
             */
            public class Ejercicio {
                static String nombreUnico(String base) {
                    throw new UnsupportedOperationException();
                }
            }
            ```
            :::
            """;

    private PaqueteDePrueba() {
    }

    static String curso(String id, String version, String previos) {
        return """
                ---
                id: %s
                titulo: Curso %s
                version: %s
                previos: [%s]
                ---

                Descripción del curso.
                """.formatted(id, id, version, previos);
    }

    static String ruta(String id, String nombre, String cursos) {
        return """
                ---
                id: %s
                nombre: %s
                cursos: [%s]
                ---

                Descripción de la ruta.
                """.formatted(id, nombre, cursos);
    }

    static String leccion(String id, String titulo, String repaso) {
        return """
                ---
                id: %s
                titulo: %s
                seccion: Fundamentos
                minutos: 20
                ---

                # %s

                Contenido de la lección.

                %s
                """.formatted(id, titulo, titulo, repaso);
    }

    static byte[] zip(Map<String, String> archivos) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
            for (Map.Entry<String, String> archivo : archivos.entrySet()) {
                zip.putNextEntry(new ZipEntry(archivo.getKey()));
                zip.write(archivo.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        } catch (IOException excepcion) {
            throw new UncheckedIOException(excepcion);
        }
        return salida.toByteArray();
    }

    static Map<String, String> leer(byte[] zip) {
        Map<String, String> archivos = new LinkedHashMap<>();
        try (ZipInputStream entrada = new ZipInputStream(new ByteArrayInputStream(zip), StandardCharsets.UTF_8)) {
            for (ZipEntry actual = entrada.getNextEntry(); actual != null; actual = entrada.getNextEntry()) {
                archivos.put(actual.getName(), new String(entrada.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (IOException excepcion) {
            throw new UncheckedIOException(excepcion);
        }
        return archivos;
    }
}
