package com.yisoft.backlog.item;

import com.yisoft.backlog.common.error.ConflictoException;
import com.yisoft.backlog.common.error.RecursoNoEncontradoException;
import com.yisoft.backlog.common.error.RegistroInvalidoException;
import com.yisoft.backlog.etiqueta.Etiqueta;
import com.yisoft.backlog.proyecto.Proyecto;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.util.StringUtils;

/**
 * Ítem del backlog. Es la raíz de su checklist y concentra las reglas de cambio de estado:
 * un regreso o un bloqueo exige justificación, y {@code hechoEn} guarda cuándo llegó a Hecho mientras siga ahí.
 * El avance se calcula con {@link Avance}; {@code avanceManual} solo existe cuando se ajustó a mano.
 */
@Entity
@Table(name = "item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proyecto_id", nullable = false)
    private Proyecto proyecto;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(length = 5000)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoItem tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoItem estado = EstadoItem.BACKLOG;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PrioridadItem prioridad;

    @Column(name = "estimacion_horas", precision = 6, scale = 2)
    private BigDecimal estimacionHoras;

    @Column(name = "fecha_compromiso")
    private LocalDate fechaCompromiso;

    @Column(name = "hecho_en")
    private Instant hechoEn;

    @Column(name = "avance_manual")
    private Integer avanceManual;

    @Column(nullable = false)
    private boolean archivado;

    @ManyToMany
    @JoinTable(name = "item_etiqueta",
            joinColumns = @JoinColumn(name = "item_id"),
            inverseJoinColumns = @JoinColumn(name = "etiqueta_id"))
    @OrderBy("nombre")
    private Set<Etiqueta> etiquetas = new LinkedHashSet<>();

    @OneToMany(mappedBy = "item", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden")
    private List<ChecklistItem> checklist = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    @UpdateTimestamp
    @Column(name = "actualizado_en", nullable = false)
    private Instant actualizadoEn;

    Item(Proyecto proyecto, DatosItem datos, Set<Etiqueta> etiquetas) {
        this.proyecto = proyecto;
        aplicar(datos, etiquetas);
    }

    void actualizar(Proyecto proyecto, DatosItem datos, Set<Etiqueta> etiquetas) {
        this.proyecto = proyecto;
        aplicar(datos, etiquetas);
    }

    EstadoItem cambiarEstado(EstadoItem destino, String justificacion, Instant ahora) {
        if (destino == estado) {
            throw new ConflictoException("El ítem ya está en " + destino);
        }
        if (estado.requiereJustificacionHacia(destino) && !StringUtils.hasText(justificacion)) {
            throw new RegistroInvalidoException("Regresar el ítem o bloquearlo requiere una justificación");
        }
        EstadoItem anterior = estado;
        estado = destino;
        hechoEn = destino == EstadoItem.HECHO ? ahora : null;
        return anterior;
    }

    void ajustarAvance(Integer manual) {
        if (manual != null && !Avance.esAjusteValido(manual)) {
            throw new RegistroInvalidoException("El avance va de 0 a 100 en pasos de " + Avance.PASO);
        }
        this.avanceManual = manual;
    }

    public int calcularAvance() {
        return Avance.calcular(estado, avanceManual, checklist.size(), contarChecklistHechos());
    }

    public int calcularAvanceChecklist() {
        return Avance.delChecklist(checklist.size(), contarChecklistHechos());
    }

    public boolean tieneAvanceManual() {
        return avanceManual != null;
    }

    void archivar() {
        this.archivado = true;
    }

    void restaurar() {
        this.archivado = false;
    }

    ChecklistItem agregarAlChecklist(String texto) {
        int orden = checklist.stream().mapToInt(ChecklistItem::getOrden).max().orElse(0) + 1;
        ChecklistItem punto = new ChecklistItem(this, texto, orden);
        checklist.add(punto);
        return punto;
    }

    ChecklistItem editarChecklist(Long puntoId, String texto, Boolean hecho) {
        ChecklistItem punto = buscarPunto(puntoId);
        punto.editar(texto, hecho);
        return punto;
    }

    void quitarDelChecklist(Long puntoId) {
        checklist.remove(buscarPunto(puntoId));
    }

    public boolean estaVencido(LocalDate hoy) {
        return fechaCompromiso != null && estado != EstadoItem.HECHO && fechaCompromiso.isBefore(hoy);
    }

    public int contarChecklistHechos() {
        return (int) checklist.stream().filter(ChecklistItem::isHecho).count();
    }

    private ChecklistItem buscarPunto(Long puntoId) {
        return checklist.stream()
                .filter(punto -> punto.getId().equals(puntoId))
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el punto de checklist " + puntoId));
    }

    private void aplicar(DatosItem datos, Set<Etiqueta> etiquetas) {
        this.titulo = datos.titulo();
        this.descripcion = datos.descripcion();
        this.tipo = datos.tipo();
        this.prioridad = datos.prioridad();
        this.estimacionHoras = datos.estimacionHoras();
        this.fechaCompromiso = datos.fechaCompromiso();
        this.etiquetas.clear();
        etiquetas.stream()
                .sorted(Comparator.comparing(Etiqueta::getNombre, String.CASE_INSENSITIVE_ORDER))
                .forEach(this.etiquetas::add);
    }
}
