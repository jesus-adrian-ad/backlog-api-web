package com.yisoft.backlog.nota;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de carpetas: alta, renombrado y movimiento sin ciclos, con nombres únicos entre hermanas,
 * y eliminación del subárbol completo con sus notas.
 */
@Service
@RequiredArgsConstructor
public class CarpetaService {

    private final CarpetaRepository carpetaRepository;
    private final NotaRepository notaRepository;

    @Transactional(readOnly = true)
    public List<CarpetaResponse> listar() {
        Map<Long, Long> conteos = notaRepository.contarPorCarpeta().stream()
                .collect(Collectors.toMap(ConteoNotas::carpetaId, ConteoNotas::total));
        return carpetaRepository.findAllByOrderByNombreAsc().stream()
                .map(carpeta -> new CarpetaResponse(carpeta.getId(), carpeta.getPadreId(), carpeta.getNombre(),
                        conteos.getOrDefault(carpeta.getId(), 0L)))
                .toList();
    }

    @Transactional
    public CarpetaResponse crear(CarpetaRequest solicitud) {
        Carpeta padre = padre(solicitud.padreId());
        String nombre = solicitud.nombre().strip();
        validarNombreUnico(padre, nombre, null);
        Carpeta carpeta = carpetaRepository.save(new Carpeta(padre, nombre));
        return new CarpetaResponse(carpeta.getId(), carpeta.getPadreId(), carpeta.getNombre(), 0);
    }

    @Transactional
    public CarpetaResponse actualizar(Long id, CarpetaRequest solicitud) {
        Carpeta carpeta = obtener(id);
        Carpeta padre = padre(solicitud.padreId());
        if (padre != null && arbol().subarbol(id).contains(padre.getId())) {
            throw new RegistroInvalidoException("Una carpeta no se puede mover dentro de sí misma ni de sus subcarpetas");
        }
        String nombre = solicitud.nombre().strip();
        validarNombreUnico(padre, nombre, id);
        carpeta.actualizar(padre, nombre);
        return new CarpetaResponse(carpeta.getId(), carpeta.getPadreId(), carpeta.getNombre(),
                notaRepository.countByCarpeta_Id(id));
    }

    @Transactional
    public void eliminar(Long id) {
        carpetaRepository.delete(obtener(id));
    }

    @Transactional(readOnly = true)
    public Carpeta obtener(Long id) {
        return carpetaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la carpeta " + id));
    }

    @Transactional(readOnly = true)
    ArbolCarpetas arbol() {
        return new ArbolCarpetas(carpetaRepository.findAll());
    }

    private Carpeta padre(Long padreId) {
        return padreId == null ? null : obtener(padreId);
    }

    private void validarNombreUnico(Carpeta padre, String nombre, Long excluirId) {
        List<Carpeta> hermanas = padre == null
                ? carpetaRepository.findAllByPadreIsNull()
                : carpetaRepository.findAllByPadre_Id(padre.getId());
        boolean repetido = hermanas.stream()
                .anyMatch(hermana -> !Objects.equals(hermana.getId(), excluirId)
                        && hermana.getNombre().equalsIgnoreCase(nombre));
        if (repetido) {
            throw new ConflictoException("Ya existe una carpeta llamada \"" + nombre + "\" en ese lugar");
        }
    }
}
