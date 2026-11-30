package com.yisoft.backlog.comentario;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Comentario} a su representación.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ComentarioMapper {

    ComentarioResponse aResponse(Comentario comentario);

    List<ComentarioResponse> aResponses(List<Comentario> comentarios);
}
