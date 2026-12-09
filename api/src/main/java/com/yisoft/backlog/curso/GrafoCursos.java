package com.yisoft.backlog.curso;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Revisa que los cursos previos no formen ciclos (A antes de B antes de A), para que el mapa por niveles exista.
 */
final class GrafoCursos {

    private GrafoCursos() {
    }

    static boolean tieneCiclo(Map<String, Set<String>> previos) {
        Set<String> terminados = new HashSet<>();
        Set<String> enCamino = new HashSet<>();
        return previos.keySet().stream().anyMatch(slug -> visitar(slug, previos, terminados, enCamino));
    }

    private static boolean visitar(String slug, Map<String, Set<String>> previos, Set<String> terminados,
            Set<String> enCamino) {
        if (terminados.contains(slug)) {
            return false;
        }
        if (!enCamino.add(slug)) {
            return true;
        }
        for (String previo : previos.getOrDefault(slug, Set.of())) {
            if (visitar(previo, previos, terminados, enCamino)) {
                return true;
            }
        }
        enCamino.remove(slug);
        terminados.add(slug);
        return false;
    }
}
