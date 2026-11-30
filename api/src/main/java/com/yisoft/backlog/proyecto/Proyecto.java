package com.yisoft.backlog.proyecto;

import com.yisoft.backlog.espacio.Espacio;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Proyecto dentro de un espacio; contiene los ítems del backlog. Se archiva en lugar de borrarse.
 */
@Entity
@Table(name = "proyecto")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Proyecto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "espacio_id", nullable = false)
    private Espacio espacio;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private boolean archivado;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    public Proyecto(Espacio espacio, String nombre, String descripcion) {
        this.espacio = espacio;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    void actualizar(Espacio espacio, String nombre, String descripcion) {
        this.espacio = espacio;
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    void archivar() {
        this.archivado = true;
    }

    void restaurar() {
        this.archivado = false;
    }

    public boolean estaActivo() {
        return !archivado && !espacio.isArchivado();
    }
}
