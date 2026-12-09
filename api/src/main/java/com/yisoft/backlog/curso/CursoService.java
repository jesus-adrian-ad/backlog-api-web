package com.yisoft.backlog.curso;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import com.yisoft.backlog.common.web.ArchivoDescarga;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Casos de uso del catálogo de cursos propios: importar o reimportar un paquete de un curso o de una ruta completa
 * (conservando el avance de las lecciones que siguen existiendo y la meta de la ruta), consultar, fijar meta y
 * previos sin ciclos, eliminar y exportar.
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
    public ImportacionResponse importar(byte[] archivo) {
        PaqueteImportado paquete = formato.leer(archivo);
        validarSinCiclos(paquete.cursos().stream()
                .collect(Collectors.toMap(CursoImportado::slug, curso -> Set.copyOf(curso.previos()))));
        Instant ahora = clock.instant();
        Map<String, Curso> importados = new LinkedHashMap<>();
        Map<String, ResumenImportacion> cambios = new HashMap<>();
        for (CursoImportado importado : paquete.cursos()) {
            Curso curso = cursoRepository.findBySlug(importado.slug()).orElseGet(() -> new Curso(importado.slug()));
            cambios.put(importado.slug(), curso.importar(importado, ahora));
            importados.put(importado.slug(), cursoRepository.save(curso));
        }
        Ruta ruta = null;
        boolean rutaNueva = false;
        if (paquete.ruta() != null) {
            Optional<Ruta> existente = rutaRepository.findBySlug(paquete.ruta().slug());
            rutaNueva = existente.isEmpty();
            ruta = importarRuta(existente.orElseGet(() -> Ruta.importada(paquete.ruta().slug())), paquete.ruta(), importados);
        }
        cursoRepository.flush();
        Catalogo catalogo = catalogo();
        List<CursoImportadoResponse> cursos = importados.values().stream()
                .map(curso -> new CursoImportadoResponse(ensamblador.resumen(curso, catalogo), cambios.get(curso.getSlug())))
                .toList();
        return new ImportacionResponse(ruta == null ? null : ensamblador.rutaResumen(ruta), rutaNueva, cursos);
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
        validarSinCiclos(Map.of(curso.getSlug(), previos));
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

    private Ruta importarRuta(Ruta ruta, RutaImportada importada, Map<String, Curso> importados) {
        boolean nombreOcupado = ruta.getId() == null
                ? rutaRepository.existsByNombreIgnoreCase(importada.nombre())
                : rutaRepository.existsByNombreIgnoreCaseAndIdNot(importada.nombre(), ruta.getId());
        if (nombreOcupado) {
            throw new ConflictoException("Ya existe otra ruta llamada \"" + importada.nombre()
                    + "\"; cámbiale el nombre en la app o en ruta.md");
        }
        ruta.aplicar(importada);
        importada.cursos().stream()
                .map(slug -> importados.containsKey(slug) ? Optional.of(importados.get(slug)) : cursoRepository.findBySlug(slug))
                .flatMap(Optional::stream)
                .forEach(ruta::agregar);
        return rutaRepository.save(ruta);
    }

    private void validarSinCiclos(Map<String, Set<String>> cambios) {
        cambios.forEach((slug, previos) -> {
            if (previos.contains(slug)) {
                throw new RegistroInvalidoException("El curso «" + slug + "» no puede ser previo de sí mismo");
            }
        });
        Map<String, Set<String>> grafo = new HashMap<>();
        cursoRepository.findAll().forEach(curso -> grafo.put(curso.getSlug(), Set.copyOf(curso.getPrevios())));
        grafo.putAll(cambios);
        if (GrafoCursos.tieneCiclo(grafo)) {
            throw new RegistroInvalidoException("Los cursos previos formarían un ciclo; revisa el orden sugerido");
        }
    }
}
