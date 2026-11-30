package com.yisoft.backlog.etiqueta;

import java.util.Collection;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Etiqueta} a su representación.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface EtiquetaMapper {

    EtiquetaResponse aResponse(Etiqueta etiqueta);

    List<EtiquetaResponse> aResponses(Collection<Etiqueta> etiquetas);
}
