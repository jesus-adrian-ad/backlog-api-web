package com.yisoft.backlog.curso;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de rutas de aprendizaje.
 */
public interface RutaRepository extends JpaRepository<Ruta, Long> {

    List<Ruta> findAllByOrderByNombreAsc();

    Optional<Ruta> findBySlug(String slug);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
