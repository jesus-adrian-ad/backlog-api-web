package com.yisoft.backlog.comentario;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acceso a datos de la bitácora de ítems.
 */
public interface ComentarioRepository extends JpaRepository<Comentario, Long> {

    List<Comentario> findAllByItemIdOrderByIdDesc(Long itemId);

    @Query("""
            select c from Comentario c
            where c.item.id in :itemIds and c.tipo = :tipo
              and c.id = (select max(c2.id) from Comentario c2 where c2.item = c.item and c2.tipo = :tipo)
            """)
    List<Comentario> findUltimosPorTipo(@Param("itemIds") Collection<Long> itemIds,
            @Param("tipo") TipoComentario tipo);
}
