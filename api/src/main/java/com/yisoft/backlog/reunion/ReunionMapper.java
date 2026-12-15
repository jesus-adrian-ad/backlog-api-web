package com.yisoft.backlog.reunion;

import com.yisoft.backlog.proyecto.Proyecto;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Reunion} y sus puntos a las respuestas de la API.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ReunionMapper {

    @Mapping(target = "traspasadoId", source = "traspasadoA.id")
    @Mapping(target = "traspasadoTitulo", source = "traspasadoA.titulo")
    PuntoResponse aPunto(PuntoReunion punto);

    @Mapping(target = "nombreTipo", expression = "java(reunion.getTipo().nombre())")
    @Mapping(target = "total", expression = "java(reunion.total())")
    @Mapping(target = "hechos", expression = "java(reunion.hechos())")
    ReunionResumenResponse aResumen(Reunion reunion);

    List<ReunionResumenResponse> aResumenes(List<Reunion> reuniones);

    default ReunionResponse aResponse(Reunion reunion, Map<Long, Proyecto> proyectos) {
        List<BloqueResponse> bloques = new ArrayList<>();
        for (Long proyectoId : reunion.getProyectoIds()) {
            Proyecto proyecto = proyectos.get(proyectoId);
            bloques.add(bloque(reunion, proyectoId, proyecto.getNombre(), proyecto.getEspacio().getNombre()));
        }
        if (reunion.tienePuntosSinProyecto()) {
            bloques.add(bloque(reunion, null, "Sin proyecto", null));
        }
        return new ReunionResponse(reunion.getId(), reunion.getTipo(), reunion.getTipo().nombre(), reunion.getTitulo(),
                reunion.getFecha(), reunion.total(), reunion.hechos(), bloques);
    }

    private BloqueResponse bloque(Reunion reunion, Long proyectoId, String nombre, String espacio) {
        List<SeccionResponse> secciones = TipoReunion.SECCIONES.stream()
                .map(seccion -> new SeccionResponse(seccion,
                        reunion.puntosDe(proyectoId, seccion).stream().map(this::aPunto).toList()))
                .toList();
        return new BloqueResponse(proyectoId, nombre, espacio, secciones);
    }
}
