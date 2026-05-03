package com.zhihuishiguang.service;

import com.zhihuishiguang.entity.MealItem;
import com.zhihuishiguang.entity.MealRecord;
import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import com.zhihuishiguang.repository.NutritionDataRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
public class HealthRuleEngine {

    @Autowired
    private NutritionDataRepository nutritionDataRepository;

    public HealthAnalysis analyzeMeal(MealRecord mealRecord, User user) {
        log.info("开始分析用餐记录，用户目标: {}", user.getFitnessGoal());
        
        HealthAnalysis analysis = new HealthAnalysis();
        
        double totalCalories = mealRecord.getTotalCalories();
        double totalProtein = mealRecord.getTotalProtein();
        double totalFat = mealRecord.getTotalFat();
        double totalCarbs = mealRecord.getTotalCarbohydrates();
        
        MacroRatio macroRatio = calculateMacroRatio(totalProtein, totalFat, totalCarbs);
        analysis.setMacroRatio(macroRatio);
        
        double healthScore = calculateHealthScore(mealRecord, user, macroRatio);
        analysis.setHealthScore(healthScore);
        
        String feedback = generateFeedback(healthScore, macroRatio, user);
        analysis.setFeedback(feedback);
        
        String goalAlignment = checkGoalAlignment(macroRatio, user.getFitnessGoal());
        analysis.setGoalAlignment(goalAlignment);
        
        List<FoodReplacement> replacements = generateReplacements(mealRecord, user);
        analysis.setReplacements(replacements);
        
        log.info("用餐分析完成，健康评分: {}", healthScore);
        
        return analysis;
    }

    public MacroRatio calculateMacroRatio(double protein, double fat, double carbs) {
        double totalMacroGrams = protein + fat + carbs;
        
        if (totalMacroGrams == 0) {
            return new MacroRatio(0.0, 0.0, 0.0);
        }
        
        double proteinCalories = protein * 4;
        double fatCalories = fat * 9;
        double carbsCalories = carbs * 4;
        double totalCaloriesFromMacros = proteinCalories + fatCalories + carbsCalories;
        
        if (totalCaloriesFromMacros == 0) {
            return new MacroRatio(0.0, 0.0, 0.0);
        }
        
        double proteinPercentage = Math.round((proteinCalories / totalCaloriesFromMacros) * 100.0) / 100.0;
        double fatPercentage = Math.round((fatCalories / totalCaloriesFromMacros) * 100.0) / 100.0;
        double carbsPercentage = Math.round((carbsCalories / totalCaloriesFromMacros) * 100.0) / 100.0;
        
        return new MacroRatio(proteinPercentage, fatPercentage, carbsPercentage);
    }

    public double calculateHealthScore(MealRecord mealRecord, User user, MacroRatio macroRatio) {
        double score = 50.0;
        
        for (MealItem item : mealRecord.getItems()) {
            Optional<NutritionData> nutritionData = nutritionDataRepository.findByFoodName(item.getFoodName());
            if (nutritionData.isPresent()) {
                NutritionData.HealthRating rating = nutritionData.get().getHealthRating();
                switch (rating) {
                    case EXCELLENT:
                        score += 8.0;
                        break;
                    case GOOD:
                        score += 4.0;
                        break;
                    case FAIR:
                        score += 0.0;
                        break;
                    case POOR:
                        score -= 5.0;
                        break;
                }
            }
        }
        
        if (mealRecord.getItems().size() > 0) {
            score = score / mealRecord.getItems().size();
        }
        
        double macroScore = evaluateMacroRatio(macroRatio, user.getFitnessGoal());
        score = (score * 0.6) + (macroScore * 0.4);
        
        double sodiumScore = evaluateSodium(mealRecord);
        score = (score * 0.85) + (sodiumScore * 0.15);
        
        score = Math.max(0.0, Math.min(100.0, score));
        
        return Math.round(score * 10.0) / 10.0;
    }

    private double evaluateMacroRatio(MacroRatio macroRatio, User.FitnessGoal goal) {
        double score = 50.0;
        
        switch (goal) {
            case FAT_LOSS:
                if (macroRatio.getProteinPercentage() >= 0.30 && macroRatio.getProteinPercentage() <= 0.40) {
                    score += 20.0;
                }
                if (macroRatio.getCarbohydratesPercentage() >= 0.25 && macroRatio.getCarbohydratesPercentage() <= 0.35) {
                    score += 20.0;
                }
                if (macroRatio.getFatPercentage() >= 0.25 && macroRatio.getFatPercentage() <= 0.35) {
                    score += 10.0;
                }
                break;
                
            case MUSCLE_GAIN:
                if (macroRatio.getProteinPercentage() >= 0.25 && macroRatio.getProteinPercentage() <= 0.35) {
                    score += 20.0;
                }
                if (macroRatio.getCarbohydratesPercentage() >= 0.40 && macroRatio.getCarbohydratesPercentage() <= 0.55) {
                    score += 20.0;
                }
                if (macroRatio.getFatPercentage() >= 0.15 && macroRatio.getFatPercentage() <= 0.25) {
                    score += 10.0;
                }
                break;
                
            case BALANCED:
            default:
                if (macroRatio.getProteinPercentage() >= 0.20 && macroRatio.getProteinPercentage() <= 0.30) {
                    score += 20.0;
                }
                if (macroRatio.getCarbohydratesPercentage() >= 0.40 && macroRatio.getCarbohydratesPercentage() <= 0.50) {
                    score += 20.0;
                }
                if (macroRatio.getFatPercentage() >= 0.25 && macroRatio.getFatPercentage() <= 0.35) {
                    score += 10.0;
                }
                break;
        }
        
        return Math.min(100.0, score);
    }

    private double evaluateSodium(MealRecord mealRecord) {
        double totalSodium = mealRecord.getItems().stream()
                .mapToDouble(item -> {
                    Optional<NutritionData> data = nutritionDataRepository.findByFoodName(item.getFoodName());
                    return data.map(nutritionData -> nutritionData.getSodium() * item.getQuantity()).orElse(0.0);
                })
                .sum();
        
        double dailyLimit = 2300.0;
        double mealLimit = dailyLimit / 3.0;
        
        if (totalSodium <= mealLimit) {
            return 100.0;
        } else if (totalSodium <= mealLimit * 1.5) {
            return 70.0;
        } else if (totalSodium <= mealLimit * 2.0) {
            return 40.0;
        } else {
            return 10.0;
        }
    }

    public String generateFeedback(double healthScore, MacroRatio macroRatio, User user) {
        StringBuilder feedback = new StringBuilder();
        
        if (healthScore >= 80.0) {
            feedback.append("太棒了！这是一顿非常健康的餐食。");
        } else if (healthScore >= 60.0) {
            feedback.append("不错！这顿饭整体健康状况良好。");
        } else if (healthScore >= 40.0) {
            feedback.append("这顿饭有一些可以改进的地方。");
        } else {
            feedback.append("建议调整这顿饭的选择。");
        }
        
        feedback.append(" 宏量营养素比例：蛋白质");
        feedback.append(Math.round(macroRatio.getProteinPercentage() * 100));
        feedback.append("%, 脂肪");
        feedback.append(Math.round(macroRatio.getFatPercentage() * 100));
        feedback.append("%, 碳水");
        feedback.append(Math.round(macroRatio.getCarbohydratesPercentage() * 100));
        feedback.append("%。");
        
        return feedback.toString();
    }

    public String checkGoalAlignment(MacroRatio macroRatio, User.FitnessGoal goal) {
        StringBuilder alignment = new StringBuilder();
        
        switch (goal) {
            case FAT_LOSS:
                alignment.append("减脂目标：");
                if (macroRatio.getProteinPercentage() >= 0.30) {
                    alignment.append("蛋白质摄入充足，");
                } else {
                    alignment.append("建议增加蛋白质摄入，");
                }
                if (macroRatio.getCarbohydratesPercentage() <= 0.40) {
                    alignment.append("碳水控制良好。");
                } else {
                    alignment.append("建议减少碳水摄入。");
                }
                break;
                
            case MUSCLE_GAIN:
                alignment.append("增肌目标：");
                if (macroRatio.getCarbohydratesPercentage() >= 0.40) {
                    alignment.append("碳水摄入充足，");
                } else {
                    alignment.append("建议增加碳水摄入，");
                }
                if (macroRatio.getProteinPercentage() >= 0.25) {
                    alignment.append("蛋白质摄入良好。");
                } else {
                    alignment.append("建议增加蛋白质摄入。");
                }
                break;
                
            case BALANCED:
            default:
                alignment.append("均衡目标：");
                if (Math.abs(macroRatio.getProteinPercentage() - 0.25) < 0.10) {
                    alignment.append("蛋白质比例适中，");
                } else {
                    alignment.append("建议调整蛋白质摄入，");
                }
                if (Math.abs(macroRatio.getCarbohydratesPercentage() - 0.45) < 0.10) {
                    alignment.append("碳水比例适中。");
                } else {
                    alignment.append("建议调整碳水摄入。");
                }
                break;
        }
        
        return alignment.toString();
    }

    public List<FoodReplacement> generateReplacements(MealRecord mealRecord, User user) {
        List<FoodReplacement> replacements = new ArrayList<>();
        
        Map<String, String> replacementMap = getReplacementMap(user.getFitnessGoal());
        
        for (MealItem item : mealRecord.getItems()) {
            String foodName = item.getFoodName();
            String foodNameCn = item.getFoodNameCn();
            
            if (replacementMap.containsKey(foodName)) {
                String replacementFood = replacementMap.get(foodName);
                Optional<NutritionData> originalData = nutritionDataRepository.findByFoodName(foodName);
                Optional<NutritionData> replacementData = nutritionDataRepository.findByFoodName(replacementFood);
                
                if (originalData.isPresent() && replacementData.isPresent()) {
                    NutritionDifference difference = new NutritionDifference(
                            replacementData.get().getCalories() - originalData.get().getCalories(),
                            replacementData.get().getProtein() - originalData.get().getProtein(),
                            replacementData.get().getFat() - originalData.get().getFat(),
                            replacementData.get().getCarbohydrates() - originalData.get().getCarbohydrates()
                    );
                    
                    String reason = generateReplacementReason(originalData.get(), replacementData.get(), user.getFitnessGoal());
                    
                    FoodReplacement replacement = new FoodReplacement();
                    replacement.setOriginalFood(foodNameCn != null ? foodNameCn : foodName);
                    replacement.setReplacementFood(replacementData.get().getFoodNameCn() != null ? 
                            replacementData.get().getFoodNameCn() : replacementFood);
                    replacement.setReason(reason);
                    replacement.setNutritionDifference(difference);
                    
                    replacements.add(replacement);
                }
            }
        }
        
        return replacements;
    }

    private Map<String, String> getReplacementMap(User.FitnessGoal goal) {
        Map<String, String> map = new HashMap<>();
        
        switch (goal) {
            case FAT_LOSS:
                map.put("hamburger", "grilled_salmon");
                map.put("pizza", "grilled_salmon");
                map.put("french_fries", "steamed_vegetables");
                map.put("cheesecake", "frozen_yogurt");
                map.put("chicken_wings", "grilled_chicken");
                map.put("hot_dog", "turkey_sandwich");
                map.put("prime_rib", "filet_mignon");
                map.put("beef_ribs", "grilled_fish");
                map.put("peking_duck", "steamed_chicken");
                break;
                
            case MUSCLE_GAIN:
                map.put("french_fries", "brown_rice");
                map.put("white_bread", "whole_grain_bread");
                map.put("cheesecake", "greek_yogurt");
                map.put("pizza", "grilled_chicken");
                map.put("hamburger", "steak");
                break;
                
            case BALANCED:
            default:
                map.put("hamburger", "grilled_chicken_sandwich");
                map.put("pizza", "vegetable_pizza");
                map.put("french_fries", "sweet_potato_fries");
                map.put("cheesecake", "fruit_salad");
                map.put("hot_dog", "grilled_sausage");
                break;
        }
        
        return map;
    }

    private String generateReplacementReason(NutritionData original, NutritionData replacement, User.FitnessGoal goal) {
        StringBuilder reason = new StringBuilder();
        
        double calorieDiff = replacement.getCalories() - original.getCalories();
        double proteinDiff = replacement.getProtein() - original.getProtein();
        
        switch (goal) {
            case FAT_LOSS:
                if (calorieDiff < 0) {
                    reason.append("减少").append(Math.abs(calorieDiff)).append("卡路里，");
                }
                if (replacement.getHealthRating().compareTo(original.getHealthRating()) > 0) {
                    reason.append("更健康的选择。");
                }
                break;
                
            case MUSCLE_GAIN:
                if (proteinDiff > 0) {
                    reason.append("增加").append(proteinDiff).append("克蛋白质，");
                }
                if (replacement.getCarbohydrates() > original.getCarbohydrates()) {
                    reason.append("提供更多能量。");
                }
                break;
                
            case BALANCED:
            default:
                if (Math.abs(calorieDiff) > 50) {
                    if (calorieDiff < 0) {
                        reason.append("热量更适中，");
                    }
                }
                reason.append("营养更均衡的选择。");
                break;
        }
        
        if (reason.length() == 0) {
            reason.append("更符合您的健康目标。");
        }
        
        return reason.toString();
    }

    public static class HealthAnalysis {
        private double healthScore;
        private String feedback;
        private String goalAlignment;
        private MacroRatio macroRatio;
        private List<FoodReplacement> replacements;

        public double getHealthScore() {
            return healthScore;
        }

        public void setHealthScore(double healthScore) {
            this.healthScore = healthScore;
        }

        public String getFeedback() {
            return feedback;
        }

        public void setFeedback(String feedback) {
            this.feedback = feedback;
        }

        public String getGoalAlignment() {
            return goalAlignment;
        }

        public void setGoalAlignment(String goalAlignment) {
            this.goalAlignment = goalAlignment;
        }

        public MacroRatio getMacroRatio() {
            return macroRatio;
        }

        public void setMacroRatio(MacroRatio macroRatio) {
            this.macroRatio = macroRatio;
        }

        public List<FoodReplacement> getReplacements() {
            return replacements;
        }

        public void setReplacements(List<FoodReplacement> replacements) {
            this.replacements = replacements;
        }
    }

    public static class MacroRatio {
        private double proteinPercentage;
        private double fatPercentage;
        private double carbohydratesPercentage;

        public MacroRatio(double proteinPercentage, double fatPercentage, double carbohydratesPercentage) {
            this.proteinPercentage = proteinPercentage;
            this.fatPercentage = fatPercentage;
            this.carbohydratesPercentage = carbohydratesPercentage;
        }

        public double getProteinPercentage() {
            return proteinPercentage;
        }

        public void setProteinPercentage(double proteinPercentage) {
            this.proteinPercentage = proteinPercentage;
        }

        public double getFatPercentage() {
            return fatPercentage;
        }

        public void setFatPercentage(double fatPercentage) {
            this.fatPercentage = fatPercentage;
        }

        public double getCarbohydratesPercentage() {
            return carbohydratesPercentage;
        }

        public void setCarbohydratesPercentage(double carbohydratesPercentage) {
            this.carbohydratesPercentage = carbohydratesPercentage;
        }
    }

    public static class FoodReplacement {
        private String originalFood;
        private String replacementFood;
        private String reason;
        private NutritionDifference nutritionDifference;

        public String getOriginalFood() {
            return originalFood;
        }

        public void setOriginalFood(String originalFood) {
            this.originalFood = originalFood;
        }

        public String getReplacementFood() {
            return replacementFood;
        }

        public void setReplacementFood(String replacementFood) {
            this.replacementFood = replacementFood;
        }

        public String getReason() {
            return reason;
        }

        public void setReason(String reason) {
            this.reason = reason;
        }

        public NutritionDifference getNutritionDifference() {
            return nutritionDifference;
        }

        public void setNutritionDifference(NutritionDifference nutritionDifference) {
            this.nutritionDifference = nutritionDifference;
        }
    }

    public static class NutritionDifference {
        private double caloriesDifference;
        private double proteinDifference;
        private double fatDifference;
        private double carbohydratesDifference;

        public NutritionDifference(double caloriesDifference, double proteinDifference, 
                                    double fatDifference, double carbohydratesDifference) {
            this.caloriesDifference = caloriesDifference;
            this.proteinDifference = proteinDifference;
            this.fatDifference = fatDifference;
            this.carbohydratesDifference = carbohydratesDifference;
        }

        public double getCaloriesDifference() {
            return caloriesDifference;
        }

        public void setCaloriesDifference(double caloriesDifference) {
            this.caloriesDifference = caloriesDifference;
        }

        public double getProteinDifference() {
            return proteinDifference;
        }

        public void setProteinDifference(double proteinDifference) {
            this.proteinDifference = proteinDifference;
        }

        public double getFatDifference() {
            return fatDifference;
        }

        public void setFatDifference(double fatDifference) {
            this.fatDifference = fatDifference;
        }

        public double getCarbohydratesDifference() {
            return carbohydratesDifference;
        }

        public void setCarbohydratesDifference(double carbohydratesDifference) {
            this.carbohydratesDifference = carbohydratesDifference;
        }
    }
}
