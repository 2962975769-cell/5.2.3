package com.zhihuishiguang.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String openId;

    @Column
    private String nickname;

    @Column
    private String avatar;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FitnessGoal fitnessGoal = FitnessGoal.BALANCED;

    @Column
    private Integer age;

    @Enumerated(EnumType.STRING)
    @Column
    private Gender gender;

    @Column
    private Double height;

    @Column
    private Double weight;

    @Column
    private Double targetWeight;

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

    public enum FitnessGoal {
        FAT_LOSS,
        MUSCLE_GAIN,
        BALANCED
    }

    public enum Gender {
        MALE,
        FEMALE
    }
}
