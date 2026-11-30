package com.yisoft.backlog.espacio;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de espacios: alta, edición, archivado y restauración, con nombres únicos entre los activos.
 */
@Service
@RequiredArgsConstructor
public class EspacioService {

    private final EspacioRepository espacioRepository;
    private final EspacioMapper espacioMapper;

    @Transactional(readOnly = true)
    public List<EspacioResponse> listar(boolean incluirArchivados) {
        List<Espacio> espacios = incluirArchivados
                ? espacioRepository.findAllByOrderByOrdenAscIdAsc()
                : espacioRepository.findAllByArchivadoFalseOrderByOrdenAscIdAsc();
        return espacioMapper.aResponses(espacios);
    }

    @Transactional
    public EspacioResponse crear(EspacioRequest solicitud) {
        String nombre = solicitud.nombre().strip();
        if (espacioRepository.existsByNombreIgnoreCaseAndArchivadoFalse(nombre)) {
            throw nombreDuplicado(nombre);
        }
        Espacio espacio = new Espacio(nombre, solicitud.color(), espacioRepository.obtenerOrdenMaximo() + 1);
        return espacioMapper.aResponse(espacioRepository.save(espacio));
    }

    @Transactional
    public EspacioResponse actualizar(Long id, EspacioRequest solicitud) {
        Espacio espacio = obtener(id);
        String nombre = solicitud.nombre().strip();
        if (espacioRepository.existsByNombreIgnoreCaseAndArchivadoFalseAndIdNot(nombre, id)) {
            throw nombreDuplicado(nombre);
        }
        espacio.actualizar(nombre, solicitud.color());
        return espacioMapper.aResponse(espacio);
    }

    @Transactional
    public void archivar(Long id) {
        obtener(id).archivar();
    }

    @Transactional
    public EspacioResponse restaurar(Long id) {
        Espacio espacio = obtener(id);
        if (espacioRepository.existsByNombreIgnoreCaseAndArchivadoFalseAndIdNot(espacio.getNombre(), id)) {
            throw nombreDuplicado(espacio.getNombre());
        }
        espacio.restaurar();
        return espacioMapper.aResponse(espacio);
    }

    @Transactional(readOnly = true)
    public Espacio obtener(Long id) {
        return espacioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el espacio " + id));
    }

    private static ConflictoException nombreDuplicado(String nombre) {
        return new ConflictoException("Ya existe un espacio activo llamado '" + nombre + "'");
    }
}
