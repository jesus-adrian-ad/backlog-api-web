package com.yisoft.backlog.espacio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Agrupador de proyectos (Trabajo, Freelance o los que se agreguen). Se archiva en lugar de borrarse.
 */
@Entity
@Table(name = "espacio")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Espacio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String nombre;

    @Column(nullable = false, length = 7)
    private String color;

    @Column(nullable = false)
    private int orden;

    @Column(nullable = false)
    private boolean archivado;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    public Espacio(String nombre, String color, int orden) {
        this.nombre = nombre;
        this.color = color;
        this.orden = orden;
    }

    void actualizar(String nombre, String color) {
        this.nombre = nombre;
        this.color = color;
    }

    void archivar() {
        this.archivado = true;
    }

    void restaurar() {
        this.archivado = false;
    }
}
