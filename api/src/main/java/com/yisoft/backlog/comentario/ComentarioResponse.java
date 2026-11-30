package com.yisoft.backlog.comentario;

import com.yisoft.backlog.item.EstadoItem;
import java.time.Instant;

/**
 * Representación de una entrada de la bitácora.
 */
public record ComentarioResponse(Long id, TipoComentario tipo, String texto, EstadoItem estadoAnterior,
        EstadoItem estadoNuevo, Instant creadoEn) {
}
