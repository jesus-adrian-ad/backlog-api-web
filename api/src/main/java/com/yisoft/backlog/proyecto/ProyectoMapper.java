package com.yisoft.backlog.proyecto;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Proyecto} a su representación.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProyectoMapper {

    @Mapping(target = "espacioId", source = "espacio.id")
    ProyectoResponse aResponse(Proyecto proyecto);

    List<ProyectoResponse> aResponses(List<Proyecto> proyectos);
}
