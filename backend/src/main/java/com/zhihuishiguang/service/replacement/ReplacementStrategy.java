package com.zhihuishiguang.service.replacement;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import com.zhihuishiguang.service.HealthRuleEngine;

import java.util.List;
import java.util.Optional;

public interface ReplacementStrategy {

    boolean supports(User.FitnessGoal goal);

    Optional<String> getReplacementFood(String originalFood);

    String generateReason(NutritionData original, NutritionData replacement);

    List<ReplacementRule> getReplacementRules();

    record ReplacementRule(
            String originalFood,
            String replacementFood,
            String reasonTemplate
    ) {}
}
