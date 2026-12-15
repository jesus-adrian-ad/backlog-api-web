package com.yisoft.backlog.reunion;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Nota de reunión (daily, weekly, puntual o 1 a 1): un título, una fecha y puntos agrupados en las secciones de su tipo.
 */
@Entity
@Table(name = "reunion")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reunion {

    static final int MAXIMO_PUNTOS = 300;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoReunion tipo;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false)
    private LocalDate fecha;

    @OneToMany(mappedBy = "reunion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PuntoReunion> puntos = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Reunion(TipoReunion tipo, String titulo, LocalDate fecha) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.fecha = fecha;
    }

    void renombrar(String titulo, LocalDate fecha) {
        this.titulo = titulo;
        this.fecha = fecha;
    }

    PuntoReunion agregarPunto(String seccion, String texto, int nivel) {
        int orden = puntos.stream().filter(p -> p.getSeccion().equals(seccion))
                .mapToInt(PuntoReunion::getOrden).max().orElse(0) + 1;
        PuntoReunion punto = new PuntoReunion(this, seccion, orden, texto, nivel);
        puntos.add(punto);
        return punto;
    }

    List<PuntoReunion> puntosDe(String seccion) {
        return puntos.stream().filter(p -> p.getSeccion().equals(seccion))
                .sorted(Comparator.comparingInt(PuntoReunion::getOrden)).toList();
    }

    public int total() {
        return puntos.size();
    }

    public int hechos() {
        return (int) puntos.stream().filter(PuntoReunion::isHecho).count();
    }
}
