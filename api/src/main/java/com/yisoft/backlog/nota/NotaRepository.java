package com.yisoft.backlog.nota;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Acceso a datos de notas, con búsqueda por especificaciones y conteos por carpeta.
 */
public interface NotaRepository extends JpaRepository<Nota, Long>, JpaSpecificationExecutor<Nota> {

    @Query("""
            select new com.yisoft.backlog.nota.ConteoNotas(n.carpeta.id, count(n))
            from Nota n where n.carpeta is not null group by n.carpeta.id
            """)
    List<ConteoNotas> contarPorCarpeta();

    long countByCarpeta_Id(Long carpetaId);

    List<Nota> findAllByCarpeta_IdInOrderByTituloAsc(Collection<Long> carpetaIds);

    List<Nota> findAllByOrderByTituloAsc();
}
