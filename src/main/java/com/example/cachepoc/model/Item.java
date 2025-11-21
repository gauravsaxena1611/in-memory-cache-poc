package com.example.cachepoc.model;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * JPA entity representing a data row in the H2 database.
 *
 * This simple but realistic data model is populated with 5,000,000 records
 * at application startup to demonstrate the performance difference between
 * direct database queries and in-memory cache access.
 *
 * Fields:
 * - id: Unique identifier (Long, primary key)
 * - name: Item name (deterministically generated as "Item-" + id)
 * - value: Item value (deterministically generated for reproducibility)
 * - createdAt: Timestamp when the item was created
 *
 * @author Cache POC Team
 */
@Entity
@Table(name = "items", indexes = {
    @Index(name = "idx_name", columnList = "name"),
    @Index(name = "idx_created_at", columnList = "created_at")
})
public class Item {

    @Id
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "item_value", nullable = false, length = 512)
    private String value;

    @Column(name = "created_at", nullable = false, columnDefinition = "TIMESTAMP")
    private Instant createdAt;

    /**
     * Default constructor for JPA.
     */
    public Item() {
    }

    /**
     * Constructor with all fields.
     */
    public Item(String name, String value, Instant createdAt) {
        this.name = name;
        this.value = value;
        this.createdAt = createdAt;
    }

    // Getters and Setters

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "Item{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", value='" + value + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}

