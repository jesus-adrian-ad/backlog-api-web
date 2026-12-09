package com.yisoft.backlog.nota;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Vista en memoria del árbol de carpetas para resolver subárboles y rutas sin consultas recursivas.
 * El número de carpetas de un usuario es pequeño, así que se arma completo en cada uso.
 */
final class ArbolCarpetas {

    private final Map<Long, Carpeta> porId = new HashMap<>();
    private final Map<Long, List<Long>> hijos = new HashMap<>();

    ArbolCarpetas(List<Carpeta> carpetas) {
        for (Carpeta carpeta : carpetas) {
            porId.put(carpeta.getId(), carpeta);
            hijos.computeIfAbsent(carpeta.getPadreId(), id -> new ArrayList<>()).add(carpeta.getId());
        }
    }

    Set<Long> subarbol(Long raizId) {
        Set<Long> resultado = new LinkedHashSet<>();
        Deque<Long> pendientes = new ArrayDeque<>(List.of(raizId));
        while (!pendientes.isEmpty()) {
            Long actual = pendientes.pop();
            if (resultado.add(actual)) {
                pendientes.addAll(hijos.getOrDefault(actual, List.of()));
            }
        }
        return resultado;
    }

    List<String> ruta(Long carpetaId) {
        List<String> segmentos = new ArrayList<>();
        Carpeta actual = porId.get(carpetaId);
        while (actual != null) {
            segmentos.addFirst(actual.getNombre());
            actual = porId.get(actual.getPadreId());
        }
        return segmentos;
    }

    List<String> rutaRelativa(Long carpetaId, Long raizId) {
        List<String> completa = ruta(carpetaId);
        if (raizId == null) {
            return completa;
        }
        return completa.subList(ruta(raizId).size() - 1, completa.size());
    }
}
