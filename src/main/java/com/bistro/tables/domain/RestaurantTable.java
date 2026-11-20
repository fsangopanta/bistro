package com.bistro.tables.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "restaurant_tables")
public class RestaurantTable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "label", nullable = false, length = 60, unique = true)
    private String label;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    protected RestaurantTable() {
        // Constructor requerido por JPA.
    }

    public RestaurantTable(String label, int capacity) {
        this.label = Objects.requireNonNull(label, "La etiqueta de la mesa es obligatoria.");
        this.capacity = capacity;
    }

    public Long getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public int getCapacity() {
        return capacity;
    }
}
