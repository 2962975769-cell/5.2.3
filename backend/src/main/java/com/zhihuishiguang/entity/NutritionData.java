package com.zhihuishiguang.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "nutrition_data", indexes = {
    @Index(name = "idx_food_name", columnList = "foodName"),
    @Index(name = "idx_food_name_cn", columnList = "foodNameCn")
})
public class NutritionData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String foodName;

    @Column
    private String foodNameCn;

    @Column(nullable = false)
    private Double calories;

    @Column(nullable = false)
    private Double protein;

    @Column(nullable = false)
    private Double fat;

    @Column(nullable = false)
    private Double carbohydrates;

    @Column
    private Double fiber;

    @Column
    private Double sodium;

    @Column
    private Double sugar;

    @Column
    private String servingUnit;

    @Column
    private Double servingSize;

    @Column(columnDefinition = "TEXT")
    private String foodCategory;

    @Enumerated(EnumType.STRING)
    @Column
    private HealthRating healthRating;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum HealthRating {
        EXCELLENT,
        GOOD,
        FAIR,
        POOR
    }
}
