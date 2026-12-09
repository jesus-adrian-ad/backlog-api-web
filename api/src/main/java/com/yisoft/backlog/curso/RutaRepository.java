package com.yisoft.backlog.curso;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de rutas de aprendizaje.
 */
public interface RutaRepository extends JpaRepository<Ruta, Long> {

    List<Ruta> findAllByOrderByNombreAsc();

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
