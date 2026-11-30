package com.yisoft.backlog.item;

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
 * Punto del checklist de un ítem. Su ciclo de vida lo controla el {@link Item} dueño.
 */
@Entity
@Table(name = "checklist_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ChecklistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, length = 200)
    private String texto;

    @Column(nullable = false)
    private boolean hecho;

    @Column(nullable = false)
    private int orden;

    ChecklistItem(Item item, String texto, int orden) {
        this.item = item;
        this.texto = texto;
        this.orden = orden;
    }

    void editar(String texto, Boolean hecho) {
        if (texto != null) {
            this.texto = texto;
        }
        if (hecho != null) {
            this.hecho = hecho;
        }
    }
}
