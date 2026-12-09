package com.yisoft.backlog.nota;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Traduce un {@link NotaFiltro} a una consulta JPA. Las carpetas llegan ya resueltas (con o sin subcarpetas).
 */
final class NotaEspecificaciones {

    private NotaEspecificaciones() {
    }

    static Specification<Nota> de(NotaFiltro filtro, Set<Long> carpetas) {
        return (root, query, cb) -> {
            List<Predicate> condiciones = new ArrayList<>();
            if (carpetas != null) {
                condiciones.add(root.get("carpeta").get("id").in(carpetas));
            }
            if (filtro.soloFijadas()) {
                condiciones.add(cb.isTrue(root.get("fijada")));
            }
            if (filtro.proyectoId() != null) {
                condiciones.add(cb.equal(root.get("proyecto").get("id"), filtro.proyectoId()));
            }
            if (filtro.leccionId() != null) {
                condiciones.add(cb.equal(root.get("leccion").get("id"), filtro.leccionId()));
            }
            if (filtro.itemId() != null) {
                condiciones.add(cb.equal(root.get("item").get("id"), filtro.itemId()));
            }
            if (StringUtils.hasText(filtro.texto())) {
                String patron = "%" + filtro.texto().strip().toLowerCase(Locale.ROOT) + "%";
                condiciones.add(cb.or(
                        cb.like(cb.lower(root.get("titulo")), patron),
                        cb.like(cb.lower(root.get("contenido")), patron)));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }
}
