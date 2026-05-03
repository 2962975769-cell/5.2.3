package com.zhihuishiguang.service.replacement;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FatLossReplacementStrategy extends AbstractReplacementStrategy {

    @Override
    protected void initReplacementRules() {
        replacementRules.addAll(List.of(
                new ReplacementRule("hamburger", "grilled_salmon", 
                        "{calorieDiff}，{healthRating}，适合减脂目标"),
                new ReplacementRule("pizza", "grilled_salmon",
                        "{calorieDiff}，{healthRating}，更适合减脂期"),
                new ReplacementRule("french_fries", "steamed_vegetables",
                        "{calorieDiff}，{healthRating}，膳食纤维更丰富"),
                new ReplacementRule("cheesecake", "frozen_yogurt",
                        "{calorieDiff}，{healthRating}，蛋白质更丰富"),
                new ReplacementRule("chicken_wings", "grilled_chicken",
                        "{calorieDiff}，{healthRating}，脂肪含量更低"),
                new ReplacementRule("hot_dog", "turkey_sandwich",
                        "{calorieDiff}，{healthRating}，更健康的蛋白质来源"),
                new ReplacementRule("prime_rib", "filet_mignon",
                        "{calorieDiff}，{healthRating}，更精瘦的选择"),
                new ReplacementRule("beef_ribs", "grilled_fish",
                        "{calorieDiff}，{healthRating}，优质蛋白质来源"),
                new ReplacementRule("peking_duck", "steamed_chicken",
                        "{calorieDiff}，{healthRating}，脂肪含量大幅降低")
        ));
    }

    @Override
    public boolean supports(User.FitnessGoal goal) {
        return User.FitnessGoal.FAT_LOSS == goal;
    }

    @Override
    public String generateReason(NutritionData original, NutritionData replacement) {
        double calorieDiff = replacement.getCalories() - original.getCalories();
        double proteinDiff = replacement.getProtein() - original.getProtein();
        
        StringBuilder reason = new StringBuilder();
        
        if (calorieDiff < -100) {
            reason.append(formatCalorieDiff(calorieDiff)).append("，");
        }
        
        if (proteinDiff > 5) {
            reason.append(formatProteinDiff(proteinDiff)).append("，");
        }
        
        String healthRating = compareHealthRating(original, replacement);
        reason.append(healthRating);
        
        reason.append("，更符合您的减脂目标。");
        
        return reason.toString();
    }
}
