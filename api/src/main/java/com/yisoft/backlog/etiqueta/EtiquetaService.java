package com.yisoft.backlog.etiqueta;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de etiquetas. Borrar una etiqueta la quita de todos los ítems que la usan.
 */
@Service
@RequiredArgsConstructor
public class EtiquetaService {

    private final EtiquetaRepository etiquetaRepository;
    private final EtiquetaMapper etiquetaMapper;

    @Transactional(readOnly = true)
    public List<EtiquetaResponse> listar() {
        return etiquetaMapper.aResponses(etiquetaRepository.findAllByOrderByNombreAsc());
    }

    @Transactional
    public EtiquetaResponse crear(EtiquetaRequest solicitud) {
        String nombre = solicitud.nombre().strip();
        if (etiquetaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la etiqueta '" + nombre + "'");
        }
        return etiquetaMapper.aResponse(etiquetaRepository.save(new Etiqueta(nombre, solicitud.color())));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!etiquetaRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la etiqueta " + id);
        }
        etiquetaRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Set<Etiqueta> obtenerTodas(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashSet<>();
        }
        Set<Long> unicos = new HashSet<>(ids);
        List<Etiqueta> encontradas = etiquetaRepository.findAllById(unicos);
        if (encontradas.size() != unicos.size()) {
            throw new RecursoNoEncontradoException("Alguna de las etiquetas indicadas no existe");
        }
        return new HashSet<>(encontradas);
    }
}
