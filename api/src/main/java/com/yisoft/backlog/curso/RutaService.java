package com.yisoft.backlog.curso;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de rutas de aprendizaje: alta, edición (con nombre único), eliminación (los cursos se quedan
 * en el catálogo), agregar y quitar cursos, y consulta del mapa con el estado de cada curso.
 */
@Service
@RequiredArgsConstructor
public class RutaService {

    private final RutaRepository rutaRepository;
    private final CursoService cursoService;
    private final CursoEnsamblador ensamblador;

    @Transactional(readOnly = true)
    public List<RutaResumenResponse> listar() {
        return rutaRepository.findAllByOrderByNombreAsc().stream().map(ensamblador::rutaResumen).toList();
    }

    @Transactional(readOnly = true)
    public RutaResponse consultar(Long id) {
        return ensamblador.ruta(obtener(id), cursoService.catalogo());
    }

    @Transactional
    public RutaResumenResponse crear(RutaRequest solicitud) {
        String nombre = solicitud.nombre().strip();
        if (rutaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe una ruta llamada \"" + nombre + "\"");
        }
        return ensamblador.rutaResumen(rutaRepository.save(new Ruta(nombre, solicitud.descripcion(), solicitud.meta())));
    }

    @Transactional
    public RutaResumenResponse actualizar(Long id, RutaRequest solicitud) {
        Ruta ruta = obtener(id);
        String nombre = solicitud.nombre().strip();
        if (rutaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw new ConflictoException("Ya existe una ruta llamada \"" + nombre + "\"");
        }
        ruta.actualizar(nombre, solicitud.descripcion(), solicitud.meta());
        return ensamblador.rutaResumen(ruta);
    }

    @Transactional
    public void eliminar(Long id) {
        rutaRepository.delete(obtener(id));
    }

    @Transactional
    public RutaResponse agregarCurso(Long id, Long cursoId) {
        Ruta ruta = obtener(id);
        if (!ruta.agregar(cursoService.obtener(cursoId))) {
            throw new ConflictoException("El curso ya está en esta ruta");
        }
        rutaRepository.flush();
        return ensamblador.ruta(ruta, cursoService.catalogo());
    }

    @Transactional
    public RutaResponse quitarCurso(Long id, Long cursoId) {
        Ruta ruta = obtener(id);
        ruta.quitar(cursoService.obtener(cursoId));
        rutaRepository.flush();
        return ensamblador.ruta(ruta, cursoService.catalogo());
    }

    private Ruta obtener(Long id) {
        return rutaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la ruta " + id));
    }
}
