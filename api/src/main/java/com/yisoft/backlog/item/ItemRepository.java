package com.yisoft.backlog.item;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a datos de ítems, con búsqueda por especificaciones y conteos para el dashboard.
 * Los conteos solo consideran ítems, proyectos y espacios activos.
 */
public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @Query("""
            select new com.yisoft.backlog.item.ConteoEstado(e.id, i.estado, count(i))
            from Item i join i.proyecto p join p.espacio e
            where i.archivado = false and p.archivado = false and e.archivado = false
            group by e.id, i.estado
            """)
    List<ConteoEstado> contarPorEspacioYEstado();

    @Query("""
            select new com.yisoft.backlog.item.AvanceFila(p.id, e.id, i.estado, i.avanceManual, count(c),
                   coalesce(sum(case when c.hecho = true then 1 else 0 end), 0))
            from Item i join i.proyecto p join p.espacio e left join i.checklist c
            where i.archivado = false and p.archivado = false and e.archivado = false
            group by i.id, p.id, e.id, i.estado, i.avanceManual
            """)
    List<AvanceFila> avancesActivos();

    @Query("""
            select count(i) from Item i join i.proyecto p join p.espacio e
            where i.archivado = false and p.archivado = false and e.archivado = false
              and i.estado <> :hecho and i.fechaCompromiso < :hoy
            """)
    long contarVencidos(@Param("hoy") LocalDate hoy, @Param("hecho") EstadoItem hecho);
}
