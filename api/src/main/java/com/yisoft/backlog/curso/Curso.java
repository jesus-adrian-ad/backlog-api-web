package com.yisoft.backlog.curso;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/**
 * Curso propio del catálogo. Se crea y actualiza importando su paquete: las lecciones se emparejan por id
 * entre versiones, así que el avance de las que siguen existiendo se conserva. Los cursos previos sugeridos
 * se guardan por id de curso, aunque ese curso aún no esté importado.
 */
@Entity
@Table(name = "curso")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(nullable = false, length = 30)
    private String version;

    @Column(nullable = false, columnDefinition = "text")
    private String descripcion;

    private LocalDate meta;

    @Column(name = "importado_en", nullable = false)
    private Instant importadoEn;

    @ElementCollection
    @CollectionTable(name = "curso_previo", joinColumns = @JoinColumn(name = "curso_id"))
    @Column(name = "previo_slug", nullable = false, length = 80)
    private Set<String> previos = new LinkedHashSet<>();

    @OneToMany(mappedBy = "curso", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden")
    private List<Leccion> lecciones = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Curso(String slug) {
        this.slug = slug;
    }

    ResumenImportacion importar(CursoImportado paquete, Instant ahora) {
        boolean nuevo = id == null;
        this.titulo = paquete.titulo();
        this.version = paquete.version();
        this.descripcion = paquete.descripcion();
        this.importadoEn = ahora;
        definirPrevios(paquete.previos());
        Map<String, Leccion> existentes = lecciones.stream()
                .collect(Collectors.toMap(Leccion::getSlug, Function.identity()));
        List<Leccion> resultado = new ArrayList<>();
        int nuevas = 0;
        int conservadas = 0;
        for (int indice = 0; indice < paquete.lecciones().size(); indice++) {
            LeccionImportada importada = paquete.lecciones().get(indice);
            Leccion leccion = existentes.remove(importada.slug());
            if (leccion == null) {
                leccion = new Leccion(this, importada.slug());
                nuevas++;
            } else if (leccion.estaCompletada()) {
                conservadas++;
            }
            leccion.aplicar(importada, indice + 1);
            resultado.add(leccion);
        }
        int eliminadas = existentes.size();
        lecciones.clear();
        lecciones.addAll(resultado);
        return new ResumenImportacion(nuevo, nuevas, resultado.size() - nuevas, eliminadas, conservadas);
    }

    void definirPrevios(Collection<String> slugs) {
        previos.clear();
        slugs.stream().filter(previo -> !previo.equals(slug)).forEach(previos::add);
    }

    void definirMeta(LocalDate meta) {
        this.meta = meta;
    }

    public int totalLecciones() {
        return lecciones.size();
    }

    public int leccionesHechas() {
        return (int) lecciones.stream().filter(Leccion::estaCompletada).count();
    }

    public int avance() {
        return lecciones.isEmpty() ? 0 : (int) Math.round(leccionesHechas() * 100.0 / lecciones.size());
    }

    public boolean estaCompleto() {
        return !lecciones.isEmpty() && leccionesHechas() == lecciones.size();
    }

    public Optional<Leccion> siguiente() {
        return lecciones.stream().filter(leccion -> !leccion.estaCompletada()).findFirst();
    }

    public Optional<Instant> ultimaActividad() {
        return lecciones.stream().map(Leccion::getCompletadaEn).filter(Objects::nonNull)
                .max(Comparator.naturalOrder());
    }

    CursoImportado comoPaquete() {
        return new CursoImportado(slug, titulo, version, descripcion, List.copyOf(previos),
                lecciones.stream().map(Leccion::comoImportada).toList());
    }
}
