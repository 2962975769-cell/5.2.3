package com.zhihuishiguang.service.replacement;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractReplacementStrategy implements ReplacementStrategy {

    protected final Map<String, String> replacementMap = new HashMap<>();
    protected final List<ReplacementRule> replacementRules = new ArrayList<>();

    protected abstract void initReplacementRules();

    protected AbstractReplacementStrategy() {
        initReplacementRules();
        initReplacementMap();
    }

    private void initReplacementMap() {
        for (ReplacementRule rule : replacementRules) {
            replacementMap.put(rule.originalFood(), rule.replacementFood());
        }
    }

    @Override
    public Optional<String> getReplacementFood(String originalFood) {
        return Optional.ofNullable(replacementMap.get(originalFood));
    }

    @Override
    public List<ReplacementRule> getReplacementRules() {
        return List.copyOf(replacementRules);
    }

    protected String formatCalorieDiff(double calorieDiff) {
        if (calorieDiff < 0) {
            return "减少" + Math.abs(Math.round(calorieDiff)) + "卡路里";
        } else if (calorieDiff > 0) {
            return "增加" + Math.round(calorieDiff) + "卡路里";
        }
        return "热量相近";
    }

    protected String formatProteinDiff(double proteinDiff) {
        if (proteinDiff > 0) {
            return "增加" + Math.round(proteinDiff) + "克蛋白质";
        } else if (proteinDiff < 0) {
            return "减少" + Math.abs(Math.round(proteinDiff)) + "克蛋白质";
        }
        return "蛋白质含量相近";
    }

    protected String formatCarbsDiff(double carbsDiff) {
        if (carbsDiff > 0) {
            return "增加" + Math.round(carbsDiff) + "克碳水化合物";
        } else if (carbsDiff < 0) {
            return "减少" + Math.abs(Math.round(carbsDiff)) + "克碳水化合物";
        }
        return "碳水化合物含量相近";
    }

    protected String compareHealthRating(NutritionData original, NutritionData replacement) {
        if (replacement.getHealthRating() == null || original.getHealthRating() == null) {
            return "更健康的选择";
        }
        
        int comparison = replacement.getHealthRating().compareTo(original.getHealthRating());
        if (comparison > 0) {
            return "更健康的选择";
        } else if (comparison == 0) {
            return "营养相当的选择";
        }
        return "替代选择";
    }
}
