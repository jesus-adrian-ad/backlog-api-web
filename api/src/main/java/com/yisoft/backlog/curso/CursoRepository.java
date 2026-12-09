package com.yisoft.backlog.curso;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos del catálogo de cursos.
 */
public interface CursoRepository extends JpaRepository<Curso, Long> {

    Optional<Curso> findBySlug(String slug);

    List<Curso> findAllByOrderByTituloAsc();
}
