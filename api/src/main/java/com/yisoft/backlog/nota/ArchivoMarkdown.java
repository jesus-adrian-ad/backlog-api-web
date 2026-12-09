package com.yisoft.backlog.nota;

import java.io.IOException;
import java.io.UncheckedIOException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Archivo recibido para importar como nota: nombre original y bytes, ya leídos de la petición.
 */
public record ArchivoMarkdown(String nombre, byte[] contenido) {

    public static ArchivoMarkdown de(MultipartFile archivo) {
        try {
            return new ArchivoMarkdown(archivo.getOriginalFilename(), archivo.getBytes());
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo leer el archivo " + archivo.getOriginalFilename(), excepcion);
        }
    }
}
