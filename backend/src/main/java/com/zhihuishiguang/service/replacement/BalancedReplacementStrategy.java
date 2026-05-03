package com.zhihuishiguang.service.replacement;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BalancedReplacementStrategy extends AbstractReplacementStrategy {

    @Override
    protected void initReplacementRules() {
        replacementRules.addAll(List.of(
                new ReplacementRule("hamburger", "grilled_chicken_sandwich",
                        "{healthRating}，营养更均衡"),
                new ReplacementRule("pizza", "vegetable_pizza",
                        "{healthRating}，蔬菜更丰富"),
                new ReplacementRule("french_fries", "sweet_potato_fries",
                        "{healthRating}，膳食纤维更丰富"),
                new ReplacementRule("cheesecake", "fruit_salad",
                        "{calorieDiff}，{healthRating}，维生素更丰富"),
                new ReplacementRule("hot_dog", "grilled_sausage",
                        "{healthRating}，更健康的选择")
        ));
    }

    @Override
    public boolean supports(User.FitnessGoal goal) {
        return User.FitnessGoal.BALANCED == goal;
    }

    @Override
    public String generateReason(NutritionData original, NutritionData replacement) {
        double calorieDiff = replacement.getCalories() - original.getCalories();
        double proteinDiff = replacement.getProtein() - original.getProtein();
        double fatDiff = replacement.getFat() - original.getFat();
        double carbsDiff = replacement.getCarbohydrates() - original.getCarbohydrates();
        
        StringBuilder reason = new StringBuilder();
        
        boolean hasSignificantChange = false;
        
        if (Math.abs(calorieDiff) > 100) {
            hasSignificantChange = true;
            if (calorieDiff < 0) {
                reason.append(formatCalorieDiff(calorieDiff)).append("，");
            }
        }
        
        if (Math.abs(proteinDiff) > 5 || Math.abs(fatDiff) > 5 || Math.abs(carbsDiff) > 10) {
            hasSignificantChange = true;
            reason.append("营养比例更均衡，");
        }
        
        if (!hasSignificantChange) {
            reason.append(compareHealthRating(original, replacement)).append("，");
        }
        
        reason.append("更符合您的均衡饮食目标。");
        
        return reason.toString();
    }
}
