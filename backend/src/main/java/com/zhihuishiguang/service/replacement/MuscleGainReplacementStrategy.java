package com.zhihuishiguang.service.replacement;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MuscleGainReplacementStrategy extends AbstractReplacementStrategy {

    @Override
    protected void initReplacementRules() {
        replacementRules.addAll(List.of(
                new ReplacementRule("french_fries", "brown_rice",
                        "{proteinDiff}，{carbsDiff}，更优质的碳水化合物来源"),
                new ReplacementRule("white_bread", "whole_grain_bread",
                        "{proteinDiff}，{carbsDiff}，膳食纤维更丰富"),
                new ReplacementRule("cheesecake", "greek_yogurt",
                        "{proteinDiff}，{calorieDiff}，更优质的蛋白质来源"),
                new ReplacementRule("pizza", "grilled_chicken",
                        "{proteinDiff}，{healthRating}，更适合增肌期"),
                new ReplacementRule("hamburger", "steak",
                        "{proteinDiff}，{healthRating}，更高蛋白质含量")
        ));
    }

    @Override
    public boolean supports(User.FitnessGoal goal) {
        return User.FitnessGoal.MUSCLE_GAIN == goal;
    }

    @Override
    public String generateReason(NutritionData original, NutritionData replacement) {
        double calorieDiff = replacement.getCalories() - original.getCalories();
        double proteinDiff = replacement.getProtein() - original.getProtein();
        double carbsDiff = replacement.getCarbohydrates() - original.getCarbohydrates();
        
        StringBuilder reason = new StringBuilder();
        
        if (proteinDiff > 5) {
            reason.append(formatProteinDiff(proteinDiff)).append("，");
        }
        
        if (carbsDiff > 10) {
            reason.append("增加").append(Math.round(carbsDiff)).append("克碳水化合物，");
        }
        
        String healthRating = compareHealthRating(original, replacement);
        reason.append(healthRating);
        
        reason.append("，更符合您的增肌目标，有助于肌肉生长。");
        
        return reason.toString();
    }
}
