package com.yisoft.backlog.espacio;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Acceso a datos de espacios.
 */
public interface EspacioRepository extends JpaRepository<Espacio, Long> {

    List<Espacio> findAllByOrderByOrdenAscIdAsc();

    List<Espacio> findAllByArchivadoFalseOrderByOrdenAscIdAsc();

    boolean existsByNombreIgnoreCaseAndArchivadoFalse(String nombre);

    boolean existsByNombreIgnoreCaseAndArchivadoFalseAndIdNot(String nombre, Long id);

    @Query("select coalesce(max(e.orden), 0) from Espacio e")
    int obtenerOrdenMaximo();
}
