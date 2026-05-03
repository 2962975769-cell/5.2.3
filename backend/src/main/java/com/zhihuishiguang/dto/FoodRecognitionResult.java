package com.zhihuishiguang.dto;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class FoodRecognitionResult {
    private Long recognitionId;
    private String foodName;
    private String foodNameCn;
    private Double confidence;
    private String status;
    private String imagePath;
    private String thumbnailPath;
    private NutritionInfo nutritionInfo;
    private HealthAnalysis healthAnalysis;
    private List<FoodReplacement> replacements;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    @Data
    public static class NutritionInfo {
        private Double calories;
        private Double protein;
        private Double fat;
        private Double carbohydrates;
        private Double fiber;
        private String servingUnit;
        private Double servingSize;
        private String foodCategory;
        private String healthRating;
    }

    @Data
    public static class HealthAnalysis {
        private Double healthScore;
        private String feedback;
        private String goalAlignment;
        private MacroRatio macroRatio;
    }

    @Data
    public static class MacroRatio {
        private Double proteinPercentage;
        private Double fatPercentage;
        private Double carbohydratesPercentage;
    }

    @Data
    public static class FoodReplacement {
        private String originalFood;
        private String replacementFood;
        private String reason;
        private NutritionDifference nutritionDifference;
    }

    @Data
    public static class NutritionDifference {
        private Double caloriesDifference;
        private Double proteinDifference;
        private Double fatDifference;
        private Double carbohydratesDifference;
    }
}
