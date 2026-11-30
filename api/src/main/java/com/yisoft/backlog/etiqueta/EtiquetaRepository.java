package com.yisoft.backlog.etiqueta;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de etiquetas.
 */
public interface EtiquetaRepository extends JpaRepository<Etiqueta, Long> {

    List<Etiqueta> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(String nombre);
}
