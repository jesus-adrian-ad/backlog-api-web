package com.yisoft.backlog.comentario;

import com.yisoft.backlog.item.EstadoItem;
import com.yisoft.backlog.item.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/**
 * Entrada inmutable en la bitácora de un ítem: comentario libre, stopper o cambio de estado con su justificación.
 */
@Entity
@Table(name = "comentario")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoComentario tipo;

    @Column(length = 2000)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_anterior", length = 20)
    private EstadoItem estadoAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_nuevo", length = 20)
    private EstadoItem estadoNuevo;

    @CreationTimestamp
    @Column(name = "creado_en", nullable = false, updatable = false)
    private Instant creadoEn;

    private Comentario(Item item, TipoComentario tipo, String texto, EstadoItem estadoAnterior,
            EstadoItem estadoNuevo) {
        this.item = item;
        this.tipo = tipo;
        this.texto = texto;
        this.estadoAnterior = estadoAnterior;
        this.estadoNuevo = estadoNuevo;
    }

    public static Comentario nota(Item item, boolean stopper, String texto) {
        return new Comentario(item, stopper ? TipoComentario.STOPPER : TipoComentario.COMENTARIO, texto, null, null);
    }

    public static Comentario cambioDeEstado(Item item, EstadoItem anterior, EstadoItem nuevo, String justificacion) {
        return new Comentario(item, TipoComentario.CAMBIO_ESTADO, justificacion, anterior, nuevo);
    }
}
