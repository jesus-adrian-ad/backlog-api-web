package com.yisoft.backlog.curso;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Ruta de aprendizaje: agrupa cursos del catálogo (un curso puede estar en varias rutas) y tiene meta opcional.
 * El orden sugerido sale de los cursos previos de cada curso, no de la ruta. Las rutas que llegan en un paquete
 * se identifican por su {@code slug} para actualizarlas al reimportar sin tocar la meta.
 */
@Entity
@Table(name = "ruta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Ruta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 80, unique = true)
    private String slug;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 500)
    private String descripcion;

    private LocalDate meta;

    @ManyToMany
    @JoinTable(name = "ruta_curso",
            joinColumns = @JoinColumn(name = "ruta_id"),
            inverseJoinColumns = @JoinColumn(name = "curso_id"))
    @OrderBy("titulo")
    private Set<Curso> cursos = new LinkedHashSet<>();

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Ruta(String nombre, String descripcion, LocalDate meta) {
        actualizar(nombre, descripcion, meta);
    }

    static Ruta importada(String slug) {
        Ruta ruta = new Ruta();
        ruta.slug = slug;
        return ruta;
    }

    void aplicar(RutaImportada importada) {
        this.nombre = importada.nombre();
        this.descripcion = importada.descripcion();
    }

    void actualizar(String nombre, String descripcion, LocalDate meta) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.meta = meta;
    }

    boolean agregar(Curso curso) {
        return cursos.add(curso);
    }

    void quitar(Curso curso) {
        cursos.remove(curso);
    }

    public int avance() {
        return cursos.isEmpty() ? 0 : (int) Math.round(cursos.stream().mapToInt(Curso::avance).average().orElse(0));
    }
}
