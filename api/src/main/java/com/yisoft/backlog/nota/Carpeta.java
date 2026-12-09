package com.yisoft.backlog.nota;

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
 * Carpeta de notas. Se anida sin límite mediante {@code padre}; sin padre está en la raíz.
 * Al eliminarla, la base de datos elimina en cascada sus subcarpetas y sus notas.
 */
@Entity
@Table(name = "carpeta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Carpeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "padre_id")
    private Carpeta padre;

    @Column(nullable = false, length = 100)
    private String nombre;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Carpeta(Carpeta padre, String nombre) {
        this.padre = padre;
        this.nombre = nombre;
    }

    void actualizar(Carpeta padre, String nombre) {
        this.padre = padre;
        this.nombre = nombre;
    }

    public Long getPadreId() {
        return padre == null ? null : padre.getId();
    }
}
