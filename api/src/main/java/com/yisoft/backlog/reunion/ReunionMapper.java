package com.yisoft.backlog.reunion;

import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Reunion} y sus puntos a las respuestas de la API.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ReunionMapper {

    PuntoResponse aPunto(PuntoReunion punto);

    @Mapping(target = "nombreTipo", expression = "java(reunion.getTipo().nombre())")
    @Mapping(target = "total", expression = "java(reunion.total())")
    @Mapping(target = "hechos", expression = "java(reunion.hechos())")
    ReunionResumenResponse aResumen(Reunion reunion);

    List<ReunionResumenResponse> aResumenes(List<Reunion> reuniones);

    default ReunionResponse aResponse(Reunion reunion) {
        List<SeccionResponse> secciones = reunion.getTipo().secciones().stream()
                .map(nombre -> new SeccionResponse(nombre, reunion.puntosDe(nombre).stream().map(this::aPunto).toList()))
                .toList();
        return new ReunionResponse(reunion.getId(), reunion.getTipo(), reunion.getTipo().nombre(), reunion.getTitulo(),
                reunion.getFecha(), reunion.total(), reunion.hechos(), secciones);
    }
}
