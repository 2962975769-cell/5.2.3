package com.zhihuishiguang.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "food_recognition")
public class FoodRecognition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private String foodName;

    @Column
    private String foodNameCn;

    @Column(nullable = false)
    private Double confidence;

    @Column(columnDefinition = "TEXT")
    private String imagePath;

    @Column(columnDefinition = "TEXT")
    private String thumbnailPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecognitionStatus status;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column
    private LocalDateTime completedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = RecognitionStatus.PENDING;
        }
    }

    public enum RecognitionStatus {
        PENDING,
        PROCESSING,
        COMPLETED,
        FAILED
    }
}
