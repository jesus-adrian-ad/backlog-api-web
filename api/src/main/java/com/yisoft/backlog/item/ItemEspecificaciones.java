package com.yisoft.backlog.item;

import com.yisoft.backlog.espacio.Espacio;
import com.yisoft.backlog.etiqueta.Etiqueta;
import com.yisoft.backlog.proyecto.Proyecto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

/**
 * Traduce un {@link ItemFiltro} a una consulta JPA, incluido el orden (omitido en la consulta de conteo).
 * Sin {@code incluirArchivados} se excluyen los ítems archivados y los de proyectos o espacios archivados.
 * Los días de {@code hechoDesde} se interpretan en la zona horaria recibida.
 */
final class ItemEspecificaciones {

    private ItemEspecificaciones() {
    }

    static Specification<Item> de(ItemFiltro filtro, ZoneId zona) {
        return (root, query, cb) -> {
            Join<Item, Proyecto> proyecto = root.join("proyecto");
            Join<Proyecto, Espacio> espacio = proyecto.join("espacio");
            List<Predicate> condiciones = new ArrayList<>();
            if (!filtro.incluirArchivados()) {
                condiciones.add(cb.isFalse(root.get("archivado")));
                condiciones.add(cb.isFalse(proyecto.get("archivado")));
                condiciones.add(cb.isFalse(espacio.get("archivado")));
            }
            if (filtro.espacioId() != null) {
                condiciones.add(cb.equal(espacio.get("id"), filtro.espacioId()));
            }
            if (filtro.proyectoId() != null) {
                condiciones.add(cb.equal(proyecto.get("id"), filtro.proyectoId()));
            }
            if (filtro.estados() != null && !filtro.estados().isEmpty()) {
                condiciones.add(root.get("estado").in(filtro.estados()));
            }
            if (filtro.prioridad() != null) {
                condiciones.add(cb.equal(root.get("prioridad"), filtro.prioridad()));
            }
            if (filtro.tipo() != null) {
                condiciones.add(cb.equal(root.get("tipo"), filtro.tipo()));
            }
            if (filtro.etiquetaId() != null) {
                condiciones.add(cb.exists(conEtiqueta(root, query, cb, filtro.etiquetaId())));
            }
            if (StringUtils.hasText(filtro.texto())) {
                String patron = "%" + filtro.texto().strip().toLowerCase(Locale.ROOT) + "%";
                condiciones.add(cb.like(cb.lower(root.get("titulo")), patron));
            }
            if (filtro.hechoDesde() != null) {
                Instant inicio = filtro.hechoDesde().atStartOfDay(zona).toInstant();
                condiciones.add(cb.greaterThanOrEqualTo(root.get("hechoEn"), inicio));
            }
            if (!Long.class.equals(query.getResultType())) {
                query.orderBy(orden(filtro.orden(), root, cb));
            }
            return cb.and(condiciones.toArray(Predicate[]::new));
        };
    }

    private static Subquery<Long> conEtiqueta(Root<Item> root, CriteriaQuery<?> query, CriteriaBuilder cb,
            Long etiquetaId) {
        Subquery<Long> subconsulta = query.subquery(Long.class);
        Root<Item> item = subconsulta.from(Item.class);
        Join<Item, Etiqueta> etiqueta = item.join("etiquetas");
        return subconsulta.select(item.get("id"))
                .where(cb.equal(item.get("id"), root.get("id")), cb.equal(etiqueta.get("id"), etiquetaId));
    }

    private static List<jakarta.persistence.criteria.Order> orden(OrdenItems orden, Root<Item> root,
            CriteriaBuilder cb) {
        Expression<Integer> pesoPrioridad = cb.<Integer>selectCase()
                .when(cb.equal(root.get("prioridad"), PrioridadItem.ALTA), PrioridadItem.ALTA.peso())
                .when(cb.equal(root.get("prioridad"), PrioridadItem.MEDIA), PrioridadItem.MEDIA.peso())
                .otherwise(PrioridadItem.BAJA.peso());
        Expression<Integer> sinHecho = cb.<Integer>selectCase()
                .when(cb.isNull(root.get("hechoEn")), 1)
                .otherwise(0);
        Expression<Integer> sinFecha = cb.<Integer>selectCase()
                .when(cb.isNull(root.get("fechaCompromiso")), 1)
                .otherwise(0);
        return switch (orden == null ? OrdenItems.COMPROMISO : orden) {
            case COMPROMISO -> List.of(cb.asc(sinFecha), cb.asc(root.get("fechaCompromiso")), cb.asc(pesoPrioridad),
                    cb.asc(root.get("id")));
            case PRIORIDAD -> List.of(cb.asc(pesoPrioridad), cb.asc(sinFecha), cb.asc(root.get("fechaCompromiso")),
                    cb.asc(root.get("id")));
            case ACTUALIZADO -> List.of(cb.desc(root.get("actualizadoEn")), cb.desc(root.get("id")));
            case TERMINADO -> List.of(cb.asc(sinHecho), cb.desc(root.get("hechoEn")), cb.desc(root.get("id")));
        };
    }
}
