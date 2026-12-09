package com.yisoft.backlog.curso;

/**
 * Qué cambió al importar un paquete: lecciones nuevas, actualizadas (por id) y eliminadas, y cuántas
 * lecciones completadas conservaron su avance.
 */
public record ResumenImportacion(boolean cursoNuevo, int nuevas, int actualizadas, int eliminadas, int avanceConservado) {
}
