package com.zhihuishiguang.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "meal_records")
public class MealRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate mealDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType mealType;

    @OneToMany(mappedBy = "mealRecord", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MealItem> items = new ArrayList<>();

    @Column(nullable = false)
    private Double totalCalories = 0.0;

    @Column(nullable = false)
    private Double totalProtein = 0.0;

    @Column(nullable = false)
    private Double totalFat = 0.0;

    @Column(nullable = false)
    private Double totalCarbohydrates = 0.0;

    @Column
    private Double healthScore;

    @Column(columnDefinition = "TEXT")
    private String healthFeedback;

    @Column(columnDefinition = "TEXT")
    private String suggestions;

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

    public void addItem(MealItem item) {
        items.add(item);
        item.setMealRecord(this);
        recalculateTotals();
    }

    public void recalculateTotals() {
        this.totalCalories = items.stream().mapToDouble(MealItem::getCalories).sum();
        this.totalProtein = items.stream().mapToDouble(MealItem::getProtein).sum();
        this.totalFat = items.stream().mapToDouble(MealItem::getFat).sum();
        this.totalCarbohydrates = items.stream().mapToDouble(MealItem::getCarbohydrates).sum();
    }

    public enum MealType {
        BREAKFAST,
        LUNCH,
        DINNER,
        SNACK
    }
}
