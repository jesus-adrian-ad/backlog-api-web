package com.yisoft.backlog.nota;

import com.yisoft.backlog.common.web.ArchivoDescarga;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Component;

/**
 * Genera los archivos de exportación: cada nota como .md (con su título como encabezado si no lo tiene)
 * y varias en un .zip que respeta la estructura de carpetas, con nombres seguros y sin colisiones.
 */
@Component
class ExportadorNotas {

    static final String TIPO_ZIP = "application/zip";
    static final String TIPO_MARKDOWN = "text/markdown;charset=UTF-8";

    ArchivoDescarga markdown(Nota nota) {
        return new ArchivoDescarga(NotaMarkdown.nombreArchivo(nota.getTitulo()) + ".md", TIPO_MARKDOWN,
                contenido(nota));
    }

    ArchivoDescarga zip(String nombre, List<Nota> notas, ArbolCarpetas arbol, Long raizId) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Set<String> usadas = new HashSet<>();
        try (ZipOutputStream zip = new ZipOutputStream(salida, StandardCharsets.UTF_8)) {
            for (Nota nota : notas) {
                String ruta = rutaUnica(carpeta(nota, arbol, raizId), NotaMarkdown.nombreArchivo(nota.getTitulo()), usadas);
                zip.putNextEntry(new ZipEntry(ruta));
                zip.write(contenido(nota));
                zip.closeEntry();
            }
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo generar el archivo .zip", excepcion);
        }
        return new ArchivoDescarga(NotaMarkdown.nombreArchivo(nombre) + ".zip", TIPO_ZIP, salida.toByteArray());
    }

    private static byte[] contenido(Nota nota) {
        return NotaMarkdown.conTitulo(nota.getTitulo(), nota.getContenido()).getBytes(StandardCharsets.UTF_8);
    }

    private static String carpeta(Nota nota, ArbolCarpetas arbol, Long raizId) {
        if (nota.getCarpetaId() == null) {
            return "";
        }
        return arbol.rutaRelativa(nota.getCarpetaId(), raizId).stream()
                .map(NotaMarkdown::nombreArchivo)
                .reduce("", (acumulado, segmento) -> acumulado + segmento + "/");
    }

    private static String rutaUnica(String carpeta, String base, Set<String> usadas) {
        String ruta = carpeta + base + ".md";
        for (int numero = 2; !usadas.add(ruta.toLowerCase()); numero++) {
            ruta = carpeta + base + " (" + numero + ").md";
        }
        return ruta;
    }
}
