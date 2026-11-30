package com.yisoft.backlog.etiqueta;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Etiqueta libre para clasificar y filtrar ítems, compartida entre todos los espacios.
 */
@Entity
@Table(name = "etiqueta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Etiqueta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String nombre;

    @Column(nullable = false, length = 7)
    private String color;

    public Etiqueta(String nombre, String color) {
        this.nombre = nombre;
        this.color = color;
    }
}
