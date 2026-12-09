package com.yisoft.backlog.proyecto;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Acceso a datos de proyectos.
 */
public interface ProyectoRepository extends JpaRepository<Proyecto, Long> {

    List<Proyecto> findAllByEspacioIdOrderByNombreAsc(Long espacioId);

    List<Proyecto> findAllByEspacioIdAndArchivadoFalseOrderByNombreAsc(Long espacioId);

    List<Proyecto> findAllByArchivadoFalseAndEspacioArchivadoFalseOrderByNombreAsc();

    boolean existsByEspacioIdAndNombreIgnoreCaseAndArchivadoFalse(Long espacioId, String nombre);

    boolean existsByEspacioIdAndNombreIgnoreCaseAndArchivadoFalseAndIdNot(Long espacioId, String nombre, Long id);

    @Query("""
            select new com.yisoft.backlog.proyecto.ConteoProyectos(p.espacio.id, count(p))
            from Proyecto p where p.archivado = false group by p.espacio.id
            """)
    List<ConteoProyectos> contarActivosPorEspacio();
}
