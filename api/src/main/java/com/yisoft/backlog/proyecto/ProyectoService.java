package com.yisoft.backlog.proyecto;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.espacio.Espacio;
import com.yisoft.backlog.espacio.EspacioService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de proyectos: alta en un espacio activo, edición (incluido moverlo de espacio),
 * archivado y restauración, con nombres únicos dentro de cada espacio.
 */
@Service
@RequiredArgsConstructor
public class ProyectoService {

    private final ProyectoRepository proyectoRepository;
    private final ProyectoMapper proyectoMapper;
    private final EspacioService espacioService;

    @Transactional(readOnly = true)
    public List<ProyectoResponse> listar(Long espacioId, boolean incluirArchivados) {
        espacioService.obtener(espacioId);
        List<Proyecto> proyectos = incluirArchivados
                ? proyectoRepository.findAllByEspacioIdOrderByNombreAsc(espacioId)
                : proyectoRepository.findAllByEspacioIdAndArchivadoFalseOrderByNombreAsc(espacioId);
        return proyectoMapper.aResponses(proyectos);
    }

    @Transactional(readOnly = true)
    public ProyectoResponse consultar(Long id) {
        return proyectoMapper.aResponse(obtener(id));
    }

    @Transactional
    public ProyectoResponse crear(Long espacioId, ProyectoRequest solicitud) {
        Espacio espacio = espacioActivo(espacioId);
        String nombre = solicitud.nombre().strip();
        if (proyectoRepository.existsByEspacioIdAndNombreIgnoreCaseAndArchivadoFalse(espacioId, nombre)) {
            throw nombreDuplicado(nombre);
        }
        Proyecto proyecto = new Proyecto(espacio, nombre, normalizar(solicitud.descripcion()));
        return proyectoMapper.aResponse(proyectoRepository.save(proyecto));
    }

    @Transactional
    public ProyectoResponse actualizar(Long id, ProyectoUpdateRequest solicitud) {
        Proyecto proyecto = obtener(id);
        Espacio espacio = espacioActivo(solicitud.espacioId());
        String nombre = solicitud.nombre().strip();
        if (proyectoRepository.existsByEspacioIdAndNombreIgnoreCaseAndArchivadoFalseAndIdNot(espacio.getId(), nombre, id)) {
            throw nombreDuplicado(nombre);
        }
        proyecto.actualizar(espacio, nombre, normalizar(solicitud.descripcion()));
        return proyectoMapper.aResponse(proyecto);
    }

    @Transactional
    public void archivar(Long id) {
        obtener(id).archivar();
    }

    @Transactional
    public ProyectoResponse restaurar(Long id) {
        Proyecto proyecto = obtener(id);
        Long espacioId = proyecto.getEspacio().getId();
        if (proyectoRepository.existsByEspacioIdAndNombreIgnoreCaseAndArchivadoFalseAndIdNot(espacioId,
                proyecto.getNombre(), id)) {
            throw nombreDuplicado(proyecto.getNombre());
        }
        proyecto.restaurar();
        return proyectoMapper.aResponse(proyecto);
    }

    @Transactional(readOnly = true)
    public Proyecto obtener(Long id) {
        return proyectoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el proyecto " + id));
    }

    @Transactional(readOnly = true)
    public Proyecto obtenerActivo(Long id) {
        Proyecto proyecto = obtener(id);
        if (!proyecto.estaActivo()) {
            throw new ConflictoException("El proyecto o su espacio están archivados");
        }
        return proyecto;
    }

    private Espacio espacioActivo(Long espacioId) {
        Espacio espacio = espacioService.obtener(espacioId);
        if (espacio.isArchivado()) {
            throw new ConflictoException("El espacio '" + espacio.getNombre() + "' está archivado");
        }
        return espacio;
    }

    private static String normalizar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.strip();
    }

    private static ConflictoException nombreDuplicado(String nombre) {
        return new ConflictoException("Ya existe un proyecto activo llamado '" + nombre + "' en este espacio");
    }
}
