package com.yisoft.backlog.espacio;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Espacio} a su representación.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface EspacioMapper {

    EspacioResponse aResponse(Espacio espacio);

    List<EspacioResponse> aResponses(List<Espacio> espacios);
}
