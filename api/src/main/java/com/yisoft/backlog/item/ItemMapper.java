package com.yisoft.backlog.item;

import com.yisoft.backlog.etiqueta.EtiquetaMapper;
import java.time.LocalDate;
import java.util.List;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

/**
 * Conversión de {@link Item} a sus representaciones; la fecha de hoy llega como contexto para calcular vencimientos.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, uses = EtiquetaMapper.class)
public interface ItemMapper {

    @Mapping(target = "proyectoId", source = "item.proyecto.id")
    @Mapping(target = "proyectoNombre", source = "item.proyecto.nombre")
    @Mapping(target = "espacioId", source = "item.proyecto.espacio.id")
    @Mapping(target = "espacioNombre", source = "item.proyecto.espacio.nombre")
    @Mapping(target = "espacioColor", source = "item.proyecto.espacio.color")
    @Mapping(target = "vencido", expression = "java(item.estaVencido(hoy))")
    @Mapping(target = "checklistHechos", expression = "java(item.contarChecklistHechos())")
    @Mapping(target = "checklistTotal", expression = "java(item.getChecklist().size())")
    @Mapping(target = "motivoEstado", source = "motivoEstado")
    @Mapping(target = "avance", expression = "java(item.calcularAvance())")
    @Mapping(target = "avanceAjustado", expression = "java(item.tieneAvanceManual())")
    ItemResumenResponse aResumen(Item item, String motivoEstado, @Context LocalDate hoy);

    @Mapping(target = "proyectoId", source = "proyecto.id")
    @Mapping(target = "proyectoNombre", source = "proyecto.nombre")
    @Mapping(target = "espacioId", source = "proyecto.espacio.id")
    @Mapping(target = "espacioNombre", source = "proyecto.espacio.nombre")
    @Mapping(target = "espacioColor", source = "proyecto.espacio.color")
    @Mapping(target = "vencido", expression = "java(item.estaVencido(hoy))")
    @Mapping(target = "avance", expression = "java(item.calcularAvance())")
    @Mapping(target = "avanceAjustado", expression = "java(item.tieneAvanceManual())")
    @Mapping(target = "avanceChecklist", expression = "java(item.calcularAvanceChecklist())")
    ItemResponse aResponse(Item item, @Context LocalDate hoy);

    ChecklistItemResponse aResponse(ChecklistItem punto);

    List<ChecklistItemResponse> aChecklist(List<ChecklistItem> puntos);
}
