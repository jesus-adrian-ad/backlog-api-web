package com.yisoft.backlog.reunion;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Punto de una sección de reunión, opcionalmente de un proyecto: una línea de texto que se marca como hecha y puede sangrarse hasta dos niveles.
 */
@Entity
@Table(name = "reunion_punto")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PuntoReunion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reunion_id")
    private Reunion reunion;

    @Column(name = "proyecto_id")
    private Long proyectoId;

    @Column(nullable = false, length = 60)
    private String seccion;

    @Column(nullable = false)
    private int orden;

    @Column(nullable = false, length = 500)
    private String texto;

    @Column(nullable = false)
    private boolean hecho;

    @Column(nullable = false)
    private int nivel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "traspasado_a_id")
    private Reunion traspasadoA;

    PuntoReunion(Reunion reunion, Long proyectoId, String seccion, int orden, String texto, int nivel) {
        this.reunion = reunion;
        this.proyectoId = proyectoId;
        this.seccion = seccion;
        this.orden = orden;
        this.texto = texto;
        this.nivel = nivel;
    }

    boolean pendiente() {
        return !hecho && traspasadoA == null;
    }

    void traspasarA(Reunion destino) {
        this.hecho = true;
        this.traspasadoA = destino;
    }

    void editar(String texto, Boolean hecho, Integer nivel) {
        if (texto != null) {
            this.texto = texto;
        }
        if (hecho != null) {
            this.hecho = hecho;
        }
        if (nivel != null) {
            this.nivel = nivel;
        }
    }
}
