package com.yisoft.backlog.nota;

import com.yisoft.backlog.curso.Leccion;
import com.yisoft.backlog.item.Item;
import com.yisoft.backlog.proyecto.Proyecto;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Nota} a sus representaciones, incluido su vínculo (proyecto, ítem o lección).
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface NotaMapper {

    @Mapping(target = "extracto", expression = "java(NotaMarkdown.extracto(nota.getTitulo(), nota.getContenido()))")
    @Mapping(target = "vinculo", expression = "java(vinculo(nota))")
    NotaResumenResponse aResumen(Nota nota);

    List<NotaResumenResponse> aResumenes(List<Nota> notas);

    @Mapping(target = "vinculo", expression = "java(vinculo(nota))")
    NotaResponse aResponse(Nota nota);

    default VinculoResponse vinculo(Nota nota) {
        Leccion leccion = nota.getLeccion();
        if (leccion != null) {
            return new VinculoResponse(TipoVinculo.LECCION, leccion.getId(), leccion.getTitulo(),
                    leccion.getCurso().getTitulo());
        }
        Item item = nota.getItem();
        if (item != null) {
            Proyecto proyecto = item.getProyecto();
            return new VinculoResponse(TipoVinculo.ITEM, item.getId(), item.getTitulo(),
                    proyecto.getEspacio().getNombre() + " · " + proyecto.getNombre());
        }
        Proyecto proyecto = nota.getProyecto();
        if (proyecto != null) {
            return new VinculoResponse(TipoVinculo.PROYECTO, proyecto.getId(), proyecto.getNombre(),
                    proyecto.getEspacio().getNombre());
        }
        return null;
    }
}
