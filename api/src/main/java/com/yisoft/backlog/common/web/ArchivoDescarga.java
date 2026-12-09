package com.yisoft.backlog.common.web;

import java.nio.charset.StandardCharsets;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/**
 * Archivo generado para descargar: nombre sugerido, tipo de contenido y bytes, con su respuesta HTTP de adjunto.
 */
public record ArchivoDescarga(String nombre, String tipoContenido, byte[] contenido) {

    public ResponseEntity<byte[]> comoRespuesta() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(tipoContenido))
                .body(contenido);
    }
}
