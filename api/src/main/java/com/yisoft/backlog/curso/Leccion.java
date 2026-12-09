package com.yisoft.backlog.curso;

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
 * Lección de un curso propio: contenido y repaso en Markdown tal como llegaron en el paquete, su posición
 * dentro del curso y cuándo se completó. El {@code slug} la identifica entre versiones del curso.
 */
@Entity
@Table(name = "leccion")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Leccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @Column(nullable = false, length = 80)
    private String slug;

    @Column(nullable = false)
    private int orden;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(length = 120)
    private String seccion;

    private Integer minutos;

    @Column(nullable = false, columnDefinition = "text")
    private String contenido;

    @Column(nullable = false, columnDefinition = "text")
    private String repaso;

    @Column(name = "completada_en")
    private Instant completadaEn;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Leccion(Curso curso, String slug) {
        this.curso = curso;
        this.slug = slug;
    }

    void aplicar(LeccionImportada importada, int orden) {
        this.orden = orden;
        this.titulo = importada.titulo();
        this.seccion = importada.seccion();
        this.minutos = importada.minutos();
        this.contenido = importada.contenido();
        this.repaso = importada.repaso();
    }

    void marcar(boolean completada, Instant ahora) {
        if (completada && completadaEn == null) {
            completadaEn = ahora;
        } else if (!completada) {
            completadaEn = null;
        }
    }

    public boolean estaCompletada() {
        return completadaEn != null;
    }

    LeccionImportada comoImportada() {
        return new LeccionImportada(slug, titulo, seccion, minutos, contenido, repaso);
    }
}
