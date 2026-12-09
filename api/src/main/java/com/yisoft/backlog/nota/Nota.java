package com.yisoft.backlog.nota;

import com.yisoft.backlog.item.Item;
import com.yisoft.backlog.proyecto.Proyecto;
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
 * Nota en Markdown. Vive en una carpeta (o en la raíz si no tiene) y puede vincularse a un proyecto
 * o a un ítem, nunca a ambos.
 */
@Entity
@Table(name = "nota")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Nota {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "carpeta_id")
    private Carpeta carpeta;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, columnDefinition = "text")
    private String contenido;

    @Column(nullable = false)
    private boolean fijada;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proyecto_id")
    private Proyecto proyecto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    private Item item;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Nota(Carpeta carpeta, String titulo, String contenido) {
        this.carpeta = carpeta;
        this.titulo = titulo;
        this.contenido = contenido;
    }

    void actualizar(Carpeta carpeta, String titulo, String contenido) {
        this.carpeta = carpeta;
        this.titulo = titulo;
        this.contenido = contenido;
    }

    void vincular(Proyecto proyecto, Item item) {
        this.proyecto = proyecto;
        this.item = item;
    }

    void fijar(boolean fijada) {
        this.fijada = fijada;
    }

    public Long getCarpetaId() {
        return carpeta == null ? null : carpeta.getId();
    }
}
