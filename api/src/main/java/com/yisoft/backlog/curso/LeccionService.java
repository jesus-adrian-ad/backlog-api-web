package com.yisoft.backlog.curso;

import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso de lecciones: consultarla con su repaso interpretado y marcarla como completada.
 */
@Service
@RequiredArgsConstructor
public class LeccionService {

    private final LeccionRepository leccionRepository;
    private final FormatoCurso formato;
    private final CursoEnsamblador ensamblador;
    private final Clock clock;

    @Transactional(readOnly = true)
    public LeccionResponse consultar(Long id) {
        Leccion leccion = obtener(id);
        return ensamblador.leccion(leccion, formato.repaso(leccion.getRepaso()));
    }

    @Transactional
    public LeccionResponse marcar(Long id, boolean completada) {
        Leccion leccion = obtener(id);
        leccion.marcar(completada, clock.instant());
        return ensamblador.leccion(leccion, formato.repaso(leccion.getRepaso()));
    }

    @Transactional(readOnly = true)
    public Leccion obtener(Long id) {
        return leccionRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la lección " + id));
    }
}
