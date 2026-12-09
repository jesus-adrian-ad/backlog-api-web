package com.yisoft.backlog.curso;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Foto del catálogo completo (cursos por id y rutas por curso) para calcular estados, previos y cursos
 * que desbloquea sin consultas por cada curso. Un usuario tiene pocos cursos, así que se arma completa.
 */
final class Catalogo {

    private final Map<String, Curso> porSlug;
    private final Map<Long, List<RutaRefResponse>> rutasPorCurso = new HashMap<>();

    Catalogo(List<Curso> cursos, List<Ruta> rutas) {
        this.porSlug = cursos.stream().collect(Collectors.toMap(Curso::getSlug, Function.identity()));
        rutas.stream().sorted(Comparator.comparing(Ruta::getNombre, String.CASE_INSENSITIVE_ORDER))
                .forEach(ruta -> ruta.getCursos().forEach(curso -> rutasPorCurso
                        .computeIfAbsent(curso.getId(), id -> new ArrayList<>())
                        .add(new RutaRefResponse(ruta.getId(), ruta.getNombre()))));
    }

    Map<String, Curso> porSlug() {
        return porSlug;
    }

    Curso curso(String slug) {
        return porSlug.get(slug);
    }

    List<RutaRefResponse> rutasDe(Curso curso) {
        return rutasPorCurso.getOrDefault(curso.getId(), List.of());
    }

    List<Curso> desbloqueadosPor(Curso curso) {
        return porSlug.values().stream()
                .filter(otro -> otro.getPrevios().contains(curso.getSlug()))
                .sorted(Comparator.comparing(Curso::getTitulo, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
