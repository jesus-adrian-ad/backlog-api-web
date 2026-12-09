package com.yisoft.backlog.nota;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de carpetas de notas.
 */
public interface CarpetaRepository extends JpaRepository<Carpeta, Long> {

    List<Carpeta> findAllByOrderByNombreAsc();

    List<Carpeta> findAllByPadreIsNull();

    List<Carpeta> findAllByPadre_Id(Long padreId);
}
