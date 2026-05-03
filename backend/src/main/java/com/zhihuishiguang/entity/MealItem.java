package com.zhihuishiguang.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "meal_items")
public class MealItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_record_id", nullable = false)
    private MealRecord mealRecord;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_recognition_id")
    private FoodRecognition foodRecognition;

    @Column(nullable = false)
    private String foodName;

    @Column
    private String foodNameCn;

    @Column(nullable = false)
    private Double quantity;

    @Column
    private String unit;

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
    private String imagePath;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
