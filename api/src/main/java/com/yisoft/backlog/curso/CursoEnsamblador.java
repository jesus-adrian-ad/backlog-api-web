package com.yisoft.backlog.curso;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Arma las respuestas del módulo de cursos con los datos calculados (avance, estado, ritmo de la meta,
 * previos, desbloqueos y rutas), usando el reloj de la aplicación para "hoy".
 */
@Component
@RequiredArgsConstructor
class CursoEnsamblador {

    private final Clock clock;

    CursoResumenResponse resumen(Curso curso, Catalogo catalogo) {
        return new CursoResumenResponse(curso.getId(), curso.getSlug(), curso.getTitulo(), curso.getVersion(),
                curso.totalLecciones(), curso.leccionesHechas(), curso.avance(),
                EstadoCurso.de(curso, catalogo.porSlug()), ritmo(curso.getMeta(), restantes(curso)),
                catalogo.rutasDe(curso), siguiente(curso), curso.ultimaActividad().orElse(null));
    }

    CursoResponse detalle(Curso curso, Catalogo catalogo) {
        List<CursoRefResponse> previos = curso.getPrevios().stream()
                .map(slug -> referencia(slug, catalogo.curso(slug)))
                .toList();
        List<CursoRefResponse> desbloquea = catalogo.desbloqueadosPor(curso).stream()
                .map(otro -> referencia(otro.getSlug(), otro))
                .toList();
        return new CursoResponse(curso.getId(), curso.getSlug(), curso.getTitulo(), curso.getVersion(),
                curso.getDescripcion(), curso.getImportadoEn(), curso.totalLecciones(), curso.leccionesHechas(),
                curso.avance(), EstadoCurso.de(curso, catalogo.porSlug()), ritmo(curso.getMeta(), restantes(curso)),
                previos, desbloquea, catalogo.rutasDe(curso), siguiente(curso), indice(curso));
    }

    LeccionResponse leccion(Leccion leccion, List<ElementoRepaso> repaso) {
        Curso curso = leccion.getCurso();
        List<Leccion> lecciones = curso.getLecciones();
        int posicion = lecciones.indexOf(leccion);
        Long anterior = posicion > 0 ? lecciones.get(posicion - 1).getId() : null;
        Long siguiente = posicion < lecciones.size() - 1 ? lecciones.get(posicion + 1).getId() : null;
        return new LeccionResponse(leccion.getId(), curso.getId(), curso.getTitulo(), curso.getVersion(),
                leccion.getOrden(), lecciones.size(), leccion.getTitulo(), leccion.getSeccion(), leccion.getMinutos(),
                leccion.getContenido(), repaso, leccion.estaCompletada(), anterior, siguiente, indice(curso));
    }

    RutaResumenResponse rutaResumen(Ruta ruta) {
        int completados = (int) ruta.getCursos().stream().filter(Curso::estaCompleto).count();
        int enCurso = (int) ruta.getCursos().stream()
                .filter(curso -> !curso.estaCompleto() && curso.leccionesHechas() > 0).count();
        return new RutaResumenResponse(ruta.getId(), ruta.getNombre(), ruta.getDescripcion(), ruta.avance(),
                ruta.getCursos().size(), completados, enCurso, ritmo(ruta.getMeta(), restantes(ruta)));
    }

    RutaResponse ruta(Ruta ruta, Catalogo catalogo) {
        Set<String> enRuta = ruta.getCursos().stream().map(Curso::getSlug).collect(Collectors.toSet());
        List<NodoRutaResponse> nodos = ruta.getCursos().stream()
                .map(curso -> nodo(curso, ruta, enRuta, catalogo))
                .toList();
        return new RutaResponse(ruta.getId(), ruta.getNombre(), ruta.getDescripcion(), ruta.avance(),
                ritmo(ruta.getMeta(), restantes(ruta)), nodos);
    }

    private NodoRutaResponse nodo(Curso curso, Ruta ruta, Set<String> enRuta, Catalogo catalogo) {
        List<Long> previos = curso.getPrevios().stream()
                .filter(enRuta::contains)
                .map(slug -> catalogo.curso(slug).getId())
                .toList();
        List<Long> desbloquea = catalogo.desbloqueadosPor(curso).stream()
                .filter(otro -> enRuta.contains(otro.getSlug()))
                .map(Curso::getId)
                .toList();
        List<String> faltan = curso.getPrevios().stream()
                .map(catalogo::curso)
                .filter(Objects::nonNull)
                .filter(previo -> !previo.estaCompleto())
                .map(Curso::getTitulo)
                .toList();
        List<String> otrasRutas = catalogo.rutasDe(curso).stream()
                .filter(otra -> !otra.id().equals(ruta.getId()))
                .map(RutaRefResponse::nombre)
                .toList();
        return new NodoRutaResponse(curso.getId(), curso.getTitulo(), curso.totalLecciones(), curso.leccionesHechas(),
                curso.avance(), EstadoCurso.de(curso, catalogo.porSlug()), previos, desbloquea, faltan,
                ritmo(curso.getMeta(), restantes(curso)), siguiente(curso), otrasRutas);
    }

    private RitmoMeta ritmo(LocalDate meta, int restantes) {
        return RitmoMeta.de(meta, restantes, LocalDate.now(clock));
    }

    private static int restantes(Curso curso) {
        return curso.totalLecciones() - curso.leccionesHechas();
    }

    private static int restantes(Ruta ruta) {
        return ruta.getCursos().stream().mapToInt(CursoEnsamblador::restantes).sum();
    }

    private static CursoRefResponse referencia(String slug, Curso curso) {
        return curso == null
                ? new CursoRefResponse(null, slug, slug, false)
                : new CursoRefResponse(curso.getId(), slug, curso.getTitulo(), curso.estaCompleto());
    }

    private static LeccionRefResponse siguiente(Curso curso) {
        return curso.siguiente()
                .map(leccion -> new LeccionRefResponse(leccion.getId(), leccion.getOrden(), leccion.getTitulo()))
                .orElse(null);
    }

    private static List<LeccionResumenResponse> indice(Curso curso) {
        return curso.getLecciones().stream()
                .map(leccion -> new LeccionResumenResponse(leccion.getId(), leccion.getSlug(), leccion.getOrden(),
                        leccion.getTitulo(), leccion.getSeccion(), leccion.getMinutos(), leccion.estaCompletada()))
                .toList();
    }
}
