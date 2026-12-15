package com.yisoft.backlog.reunion;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Nota de reunión (daily, weekly, puntual o 1 a 1): un título, una fecha y puntos agrupados por proyecto del backlog y por sección.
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

    @ElementCollection
    @CollectionTable(name = "reunion_proyecto", joinColumns = @JoinColumn(name = "reunion_id"))
    @OrderColumn(name = "orden")
    @Column(name = "proyecto_id", nullable = false)
    private List<Long> proyectoIds = new ArrayList<>();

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

    boolean agregarProyecto(Long proyectoId) {
        if (proyectoIds.contains(proyectoId)) {
            return false;
        }
        proyectoIds.add(proyectoId);
        return true;
    }

    boolean quitarProyecto(Long proyectoId) {
        if (!proyectoIds.remove(proyectoId)) {
            return false;
        }
        puntos.removeIf(p -> proyectoId.equals(p.getProyectoId()));
        return true;
    }

    boolean tieneProyecto(Long proyectoId) {
        return proyectoId == null || proyectoIds.contains(proyectoId);
    }

    boolean tienePuntosSinProyecto() {
        return puntos.stream().anyMatch(p -> p.getProyectoId() == null);
    }

    PuntoReunion agregarPunto(Long proyectoId, String seccion, String texto, int nivel) {
        int orden = puntos.stream()
                .filter(p -> Objects.equals(p.getProyectoId(), proyectoId) && p.getSeccion().equals(seccion))
                .mapToInt(PuntoReunion::getOrden).max().orElse(0) + 1;
        PuntoReunion punto = new PuntoReunion(this, proyectoId, seccion, orden, texto, nivel);
        puntos.add(punto);
        return punto;
    }

    List<PuntoReunion> pendientes() {
        return puntos.stream().filter(PuntoReunion::pendiente)
                .sorted(Comparator.comparingInt(PuntoReunion::getOrden).thenComparing(PuntoReunion::getId)).toList();
    }

    int traerPendientes(Reunion origen) {
        List<PuntoReunion> pendientes = origen.pendientes();
        for (PuntoReunion pendiente : pendientes) {
            if (pendiente.getProyectoId() != null) {
                agregarProyecto(pendiente.getProyectoId());
            }
            agregarPunto(pendiente.getProyectoId(), pendiente.getSeccion(), pendiente.getTexto(), pendiente.getNivel());
            pendiente.traspasarA(this);
        }
        return pendientes.size();
    }

    List<PuntoReunion> puntosDe(Long proyectoId, String seccion) {
        return puntos.stream()
                .filter(p -> Objects.equals(p.getProyectoId(), proyectoId) && p.getSeccion().equals(seccion))
                .sorted(Comparator.comparingInt(PuntoReunion::getOrden)).toList();
    }

    public int total() {
        return puntos.size();
    }

    public int hechos() {
        return (int) puntos.stream().filter(PuntoReunion::isHecho).count();
    }
}
