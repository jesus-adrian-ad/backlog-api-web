package com.yisoft.backlog.curso;

/**
 * Lección leída de un paquete de curso: metadatos, contenido en Markdown y el Markdown de su repaso (ya validado).
 */
public record LeccionImportada(
        String slug,
        String titulo,
        String seccion,
        Integer minutos,
        String contenido,
        String repaso) {
}
