package com.yisoft.backlog.usuario;

import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

/**
 * Conversión de la entidad {@link Usuario} a su representación pública.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface UsuarioMapper {

    UsuarioResponse aResponse(Usuario usuario);
}
