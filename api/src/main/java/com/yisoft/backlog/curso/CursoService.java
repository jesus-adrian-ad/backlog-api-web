package com.yisoft.backlog.curso;

import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import com.yisoft.backlog.common.web.ArchivoDescarga;
import java.time.Clock;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso del catálogo de cursos propios: importar o reimportar un paquete (conservando el avance de las
 * lecciones que siguen existiendo), consultar, fijar meta y previos sin ciclos, eliminar y exportar.
 */
@Service
@RequiredArgsConstructor
public class CursoService {

    private static final String TIPO_ZIP = "application/zip";

    private final CursoRepository cursoRepository;
    private final RutaRepository rutaRepository;
    private final FormatoCurso formato;
    private final CursoEnsamblador ensamblador;
    private final Clock clock;

    @Transactional
    public ImportacionResponse importar(byte[] paquete) {
        CursoImportado importado = formato.leer(paquete);
        validarSinCiclos(importado.slug(), importado.previos());
        Curso curso = cursoRepository.findBySlug(importado.slug()).orElseGet(() -> new Curso(importado.slug()));
        ResumenImportacion cambios = curso.importar(importado, clock.instant());
        cursoRepository.saveAndFlush(curso);
        return new ImportacionResponse(ensamblador.resumen(curso, catalogo()), cambios);
    }

    @Transactional(readOnly = true)
    public List<CursoResumenResponse> listar() {
        Catalogo catalogo = catalogo();
        return cursoRepository.findAllByOrderByTituloAsc().stream()
                .map(curso -> ensamblador.resumen(curso, catalogo))
                .toList();
    }

    @Transactional(readOnly = true)
    public CursoResponse consultar(Long id) {
        return ensamblador.detalle(obtener(id), catalogo());
    }

    @Transactional
    public CursoResponse definirMeta(Long id, MetaRequest solicitud) {
        Curso curso = obtener(id);
        curso.definirMeta(solicitud.meta());
        return ensamblador.detalle(curso, catalogo());
    }

    @Transactional
    public CursoResponse definirPrevios(Long id, PreviosRequest solicitud) {
        Curso curso = obtener(id);
        Set<String> previos = new HashSet<>();
        for (Long previoId : solicitud.cursoIds()) {
            if (previoId.equals(id)) {
                throw new RegistroInvalidoException("Un curso no puede ser previo de sí mismo");
            }
            previos.add(obtener(previoId).getSlug());
        }
        validarSinCiclos(curso.getSlug(), previos);
        curso.definirPrevios(previos);
        return ensamblador.detalle(curso, catalogo());
    }

    @Transactional
    public void eliminar(Long id) {
        Curso curso = obtener(id);
        rutaRepository.findAll().forEach(ruta -> ruta.quitar(curso));
        cursoRepository.delete(curso);
    }

    @Transactional(readOnly = true)
    public ArchivoDescarga exportar(Long id) {
        Curso curso = obtener(id);
        return new ArchivoDescarga(curso.getSlug() + "-v" + curso.getVersion() + ".zip", TIPO_ZIP,
                formato.escribir(curso.comoPaquete()));
    }

    Curso obtener(Long id) {
        return cursoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el curso " + id));
    }

    Catalogo catalogo() {
        return new Catalogo(cursoRepository.findAll(), rutaRepository.findAll());
    }

    private void validarSinCiclos(String slug, Collection<String> previos) {
        if (previos.contains(slug)) {
            throw new RegistroInvalidoException("Un curso no puede ser previo de sí mismo");
        }
        Map<String, Set<String>> grafo = new HashMap<>();
        cursoRepository.findAll().forEach(curso -> grafo.put(curso.getSlug(), Set.copyOf(curso.getPrevios())));
        grafo.put(slug, Set.copyOf(previos));
        if (GrafoCursos.tieneCiclo(grafo)) {
            throw new RegistroInvalidoException("Los cursos previos formarían un ciclo; revisa el orden sugerido");
        }
    }
}
