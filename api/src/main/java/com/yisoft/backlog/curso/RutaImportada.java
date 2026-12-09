package com.yisoft.backlog.curso;

import java.util.List;

/**
 * Ruta leída del {@code ruta.md} de un paquete: identificador estable, nombre, descripción y los cursos que la
 * forman (por id; los que aún no existen se agregan cuando se importen).
 */
public record RutaImportada(String slug, String nombre, String descripcion, List<String> cursos) {
}
