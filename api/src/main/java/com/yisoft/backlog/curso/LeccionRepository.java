package com.yisoft.backlog.curso;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de lecciones.
 */
public interface LeccionRepository extends JpaRepository<Leccion, Long> {
}
