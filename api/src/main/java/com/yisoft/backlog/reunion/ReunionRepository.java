package com.yisoft.backlog.reunion;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acceso a datos de reuniones con sus puntos, de la más reciente a la más antigua.
 */
public interface ReunionRepository extends JpaRepository<Reunion, Long> {

    @EntityGraph(attributePaths = "puntos")
    List<Reunion> findAllByOrderByFechaDescIdDesc();

    @EntityGraph(attributePaths = "puntos")
    List<Reunion> findAllByTipoOrderByFechaDescIdDesc(TipoReunion tipo);

    @EntityGraph(attributePaths = "puntos")
    Optional<Reunion> findByTipoAndFecha(TipoReunion tipo, LocalDate fecha);

    @EntityGraph(attributePaths = "puntos")
    Optional<Reunion> findFirstByTipoAndFechaBetweenOrderByFechaAsc(TipoReunion tipo, LocalDate desde,
            LocalDate hasta);

    @EntityGraph(attributePaths = "puntos")
    Optional<Reunion> findFirstByTipoAndFechaBeforeOrderByFechaDescIdDesc(TipoReunion tipo, LocalDate fecha);

    @EntityGraph(attributePaths = "puntos")
    Optional<Reunion> findWithPuntosById(Long id);
}
