package com.zhihuishiguang.service;

import com.zhihuishiguang.config.HealthScoreProperties;
import com.zhihuishiguang.entity.MealItem;
import com.zhihuishiguang.entity.MealRecord;
import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.entity.User;
import com.zhihuishiguang.repository.NutritionDataRepository;
import com.zhihuishiguang.service.replacement.ReplacementStrategy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class HealthRuleEngine {

    @Autowired
    private NutritionDataRepository nutritionDataRepository;

    @Autowired
    private HealthScoreProperties healthScoreProperties;

    @Autowired
    private List<ReplacementStrategy> replacementStrategies;

    public HealthAnalysis analyzeMeal(MealRecord mealRecord, User user) {
        log.info("开始分析用餐记录，用户目标: {}", user.getFitnessGoal());
        
        if (mealRecord == null) {
            log.warn("用餐记录为空，返回默认分析结果");
            return createEmptyAnalysis();
        }
        
        if (user == null) {
            log.warn("用户信息为空，使用默认均衡目标");
            user = createDefaultUser();
        }

        HealthAnalysis analysis = new HealthAnalysis();
        
        double totalCalories = mealRecord.getTotalCalories() != null ? mealRecord.getTotalCalories() : 0.0;
        double totalProtein = mealRecord.getTotalProtein() != null ? mealRecord.getTotalProtein() : 0.0;
        double totalFat = mealRecord.getTotalFat() != null ? mealRecord.getTotalFat() : 0.0;
        double totalCarbs = mealRecord.getTotalCarbohydrates() != null ? mealRecord.getTotalCarbohydrates() : 0.0;
        
        MacroRatio macroRatio = calculateMacroRatio(totalProtein, totalFat, totalCarbs);
        analysis.setMacroRatio(macroRatio);
        
        Map<String, NutritionData> nutritionCache = batchLoadNutritionData(mealRecord);
        
        double healthScore = calculateHealthScore(mealRecord, user, macroRatio, nutritionCache);
        analysis.setHealthScore(healthScore);
        
        String feedback = generateDetailedFeedback(healthScore, macroRatio, user);
        analysis.setFeedback(feedback);
        
        String goalAlignment = checkGoalAlignment(macroRatio, user.getFitnessGoal());
        analysis.setGoalAlignment(goalAlignment);
        
        List<FoodReplacement> replacements = generateReplacements(mealRecord, user, nutritionCache);
        analysis.setReplacements(replacements);
        
        log.info("用餐分析完成，健康评分: {}", healthScore);
        
        return analysis;
    }

    public MacroRatio calculateMacroRatio(double protein, double fat, double carbs) {
        if (Double.isNaN(protein) || Double.isNaN(fat) || Double.isNaN(carbs) ||
            Double.isInfinite(protein) || Double.isInfinite(fat) || Double.isInfinite(carbs)) {
            log.warn("宏量营养素参数包含无效值，返回默认比例");
            return new MacroRatio(0.0, 0.0, 0.0);
        }
        
        protein = Math.max(0.0, protein);
        fat = Math.max(0.0, fat);
        carbs = Math.max(0.0, carbs);
        
        double totalMacroGrams = protein + fat + carbs;
        
        if (totalMacroGrams <= 0.001) {
            log.debug("总宏量营养素为零，返回默认比例");
            return new MacroRatio(0.0, 0.0, 0.0);
        }
        
        double proteinCalories = protein * 4;
        double fatCalories = fat * 9;
        double carbsCalories = carbs * 4;
        double totalCaloriesFromMacros = proteinCalories + fatCalories + carbsCalories;
        
        if (totalCaloriesFromMacros <= 0.001) {
            log.debug("宏量营养素总热量为零，返回默认比例");
            return new MacroRatio(0.0, 0.0, 0.0);
        }
        
        double proteinPercentage = roundToTwoDecimals(proteinCalories / totalCaloriesFromMacros);
        double fatPercentage = roundToTwoDecimals(fatCalories / totalCaloriesFromMacros);
        double carbsPercentage = roundToTwoDecimals(carbsCalories / totalCaloriesFromMacros);
        
        return new MacroRatio(proteinPercentage, fatPercentage, carbsPercentage);
    }

    private Map<String, NutritionData> batchLoadNutritionData(MealRecord mealRecord) {
        if (mealRecord == null || CollectionUtils.isEmpty(mealRecord.getItems())) {
            log.debug("没有用餐项目，返回空缓存");
            return Collections.emptyMap();
        }
        
        Set<String> foodNames = mealRecord.getItems().stream()
                .map(MealItem::getFoodName)
                .filter(Objects::nonNull)
                .filter(name -> !name.isEmpty())
                .collect(Collectors.toSet());
        
        if (foodNames.isEmpty()) {
            log.debug("没有有效的食物名称，返回空缓存");
            return Collections.emptyMap();
        }
        
        log.debug("批量查询 {} 种食物的营养数据", foodNames.size());
        List<NutritionData> nutritionDataList = nutritionDataRepository.findByFoodNameIn(foodNames);
        
        Map<String, NutritionData> cache = nutritionDataList.stream()
                .filter(data -> data.getFoodName() != null)
                .collect(Collectors.toMap(
                        NutritionData::getFoodName,
                        data -> data,
                        (existing, replacement) -> existing
                ));
        
        log.debug("成功加载 {} 条营养数据到缓存", cache.size());
        return cache;
    }

    public double calculateHealthScore(MealRecord mealRecord, User user, MacroRatio macroRatio) {
        Map<String, NutritionData> cache = batchLoadNutritionData(mealRecord);
        return calculateHealthScore(mealRecord, user, macroRatio, cache);
    }

    public double calculateHealthScore(MealRecord mealRecord, User user, MacroRatio macroRatio, 
                                        Map<String, NutritionData> nutritionCache) {
        if (mealRecord == null) {
            log.warn("用餐记录为空，返回默认评分50.0");
            return 50.0;
        }
        
        double score = healthScoreProperties.getMacroTargets().getBaseScore();
        int validItemCount = 0;
        
        HealthScoreProperties.RatingWeights ratingWeights = healthScoreProperties.getRatingWeights();
        List<MealItem> items = mealRecord.getItems();
        
        if (!CollectionUtils.isEmpty(items)) {
            for (MealItem item : items) {
                String foodName = item.getFoodName();
                if (foodName == null || foodName.isEmpty()) {
                    continue;
                }
                
                NutritionData nutritionData = nutritionCache.get(foodName);
                if (nutritionData != null && nutritionData.getHealthRating() != null) {
                    validItemCount++;
                    
                    switch (nutritionData.getHealthRating()) {
                        case EXCELLENT:
                            score += ratingWeights.getExcellent();
                            break;
                        case GOOD:
                            score += ratingWeights.getGood();
                            break;
                        case FAIR:
                            score += ratingWeights.getFair();
                            break;
                        case POOR:
                            score += ratingWeights.getPoor();
                            break;
                    }
                }
            }
            
            if (validItemCount > 0) {
                score = score / validItemCount;
            }
        }
        
        HealthScoreProperties.MacroWeights macroWeights = healthScoreProperties.getMacroWeights();
        double macroScore = evaluateMacroRatio(macroRatio, user != null ? user.getFitnessGoal() : User.FitnessGoal.BALANCED);
        score = (score * macroWeights.getFoodRatingWeight()) + (macroScore * macroWeights.getMacroRatioWeight());
        
        double sodiumScore = evaluateSodium(mealRecord, nutritionCache);
        score = (score * macroWeights.getAfterMacroWeight()) + (sodiumScore * macroWeights.getSodiumWeight());
        
        score = Math.max(0.0, Math.min(100.0, score));
        
        return roundToOneDecimal(score);
    }

    private double evaluateMacroRatio(MacroRatio macroRatio, User.FitnessGoal goal) {
        if (macroRatio == null) {
            log.warn("宏量比例为空，返回默认评分50.0");
            return healthScoreProperties.getMacroTargets().getBaseScore();
        }
        
        double score = healthScoreProperties.getMacroTargets().getBaseScore();
        HealthScoreProperties.TargetConfig targetConfig = getTargetConfig(goal);
        HealthScoreProperties.MacroTargets targets = healthScoreProperties.getMacroTargets();
        
        if (isWithinRange(macroRatio.getProteinPercentage(), targetConfig.getProteinMin(), targetConfig.getProteinMax())) {
            score += targets.getProteinReward();
        }
        
        if (isWithinRange(macroRatio.getCarbohydratesPercentage(), targetConfig.getCarbsMin(), targetConfig.getCarbsMax())) {
            score += targets.getCarbsReward();
        }
        
        if (isWithinRange(macroRatio.getFatPercentage(), targetConfig.getFatMin(), targetConfig.getFatMax())) {
            score += targets.getFatReward();
        }
        
        return Math.min(100.0, score);
    }

    private HealthScoreProperties.TargetConfig getTargetConfig(User.FitnessGoal goal) {
        HealthScoreProperties.MacroTargets targets = healthScoreProperties.getMacroTargets();
        return switch (goal) {
            case FAT_LOSS -> targets.getFatLoss();
            case MUSCLE_GAIN -> targets.getMuscleGain();
            case BALANCED -> targets.getBalanced();
        };
    }

    private boolean isWithinRange(double value, double min, double max) {
        return value >= min && value <= max;
    }

    private double evaluateSodium(MealRecord mealRecord, Map<String, NutritionData> nutritionCache) {
        if (mealRecord == null || CollectionUtils.isEmpty(mealRecord.getItems())) {
            log.debug("没有用餐项目，返回默认钠评分100.0");
            return healthScoreProperties.getSodium().getExcellentScore();
        }
        
        double totalSodium = 0.0;
        HealthScoreProperties.SodiumConfig sodiumConfig = healthScoreProperties.getSodium();
        
        for (MealItem item : mealRecord.getItems()) {
            String foodName = item.getFoodName();
            if (foodName == null || foodName.isEmpty()) {
                continue;
            }
            
            NutritionData nutritionData = nutritionCache.get(foodName);
            if (nutritionData != null && nutritionData.getSodium() != null) {
                double quantity = item.getQuantity() != null ? item.getQuantity() : 1.0;
                totalSodium += nutritionData.getSodium() * quantity;
            }
        }
        
        double dailyLimit = sodiumConfig.getDailyLimit();
        double mealLimit = dailyLimit / 3.0;
        
        if (totalSodium <= mealLimit * sodiumConfig.getExcellentLimit()) {
            return sodiumConfig.getExcellentScore();
        } else if (totalSodium <= mealLimit * sodiumConfig.getGoodLimit()) {
            return sodiumConfig.getGoodScore();
        } else if (totalSodium <= mealLimit * sodiumConfig.getFairLimit()) {
            return sodiumConfig.getFairScore();
        } else {
            return sodiumConfig.getPoorScore();
        }
    }

    public String generateDetailedFeedback(double healthScore, MacroRatio macroRatio, User user) {
        StringBuilder feedback = new StringBuilder();
        HealthScoreProperties.FeedbackConfig feedbackConfig = healthScoreProperties.getFeedback();
        User.FitnessGoal goal = user != null ? user.getFitnessGoal() : User.FitnessGoal.BALANCED;
        
        if (healthScore >= feedbackConfig.getExcellentThreshold()) {
            feedback.append("太棒了！这是一顿非常健康的餐食。");
        } else if (healthScore >= feedbackConfig.getGoodThreshold()) {
            feedback.append("不错！这顿饭整体健康状况良好。");
        } else if (healthScore >= feedbackConfig.getFairThreshold()) {
            feedback.append("这顿饭有一些可以改进的地方。");
        } else {
            feedback.append("建议调整这顿饭的选择。");
        }
        
        feedback.append(" ");
        
        if (macroRatio != null) {
            HealthScoreProperties.TargetConfig targetConfig = getTargetConfig(goal);
            double severeDeviation = feedbackConfig.getSevereDeviation();
            double moderateDeviation = feedbackConfig.getModerateDeviation();
            double mildDeviation = feedbackConfig.getMildDeviation();
            
            double proteinDeviation = calculateDeviation(macroRatio.getProteinPercentage(), 
                    targetConfig.getProteinMin(), targetConfig.getProteinMax());
            double carbsDeviation = calculateDeviation(macroRatio.getCarbohydratesPercentage(),
                    targetConfig.getCarbsMin(), targetConfig.getCarbsMax());
            double fatDeviation = calculateDeviation(macroRatio.getFatPercentage(),
                    targetConfig.getFatMin(), targetConfig.getFatMax());
            
            List<String> suggestions = new ArrayList<>();
            
            if (proteinDeviation >= severeDeviation) {
                if (macroRatio.getProteinPercentage() < targetConfig.getProteinMin()) {
                    suggestions.add(String.format("蛋白质摄入严重不足（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getProteinPercentage() * 100,
                            targetConfig.getProteinMin() * 100,
                            targetConfig.getProteinMax() * 100));
                } else {
                    suggestions.add(String.format("蛋白质摄入严重超标（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getProteinPercentage() * 100,
                            targetConfig.getProteinMin() * 100,
                            targetConfig.getProteinMax() * 100));
                }
            } else if (proteinDeviation >= moderateDeviation) {
                if (macroRatio.getProteinPercentage() < targetConfig.getProteinMin()) {
                    suggestions.add(String.format("蛋白质摄入略低（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getProteinPercentage() * 100,
                            targetConfig.getProteinMin() * 100,
                            targetConfig.getProteinMax() * 100));
                } else {
                    suggestions.add(String.format("蛋白质摄入略高（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getProteinPercentage() * 100,
                            targetConfig.getProteinMin() * 100,
                            targetConfig.getProteinMax() * 100));
                }
            }
            
            if (carbsDeviation >= severeDeviation) {
                if (macroRatio.getCarbohydratesPercentage() < targetConfig.getCarbsMin()) {
                    suggestions.add(String.format("碳水化合物摄入严重不足（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getCarbohydratesPercentage() * 100,
                            targetConfig.getCarbsMin() * 100,
                            targetConfig.getCarbsMax() * 100));
                } else {
                    suggestions.add(String.format("碳水化合物摄入严重超标（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getCarbohydratesPercentage() * 100,
                            targetConfig.getCarbsMin() * 100,
                            targetConfig.getCarbsMax() * 100));
                }
            } else if (carbsDeviation >= moderateDeviation) {
                if (macroRatio.getCarbohydratesPercentage() < targetConfig.getCarbsMin()) {
                    suggestions.add(String.format("碳水化合物摄入略低（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getCarbohydratesPercentage() * 100,
                            targetConfig.getCarbsMin() * 100,
                            targetConfig.getCarbsMax() * 100));
                } else {
                    suggestions.add(String.format("碳水化合物摄入略高（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getCarbohydratesPercentage() * 100,
                            targetConfig.getCarbsMin() * 100,
                            targetConfig.getCarbsMax() * 100));
                }
            }
            
            if (fatDeviation >= severeDeviation) {
                if (macroRatio.getFatPercentage() < targetConfig.getFatMin()) {
                    suggestions.add(String.format("脂肪摄入严重不足（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getFatPercentage() * 100,
                            targetConfig.getFatMin() * 100,
                            targetConfig.getFatMax() * 100));
                } else {
                    suggestions.add(String.format("脂肪摄入严重超标（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getFatPercentage() * 100,
                            targetConfig.getFatMin() * 100,
                            targetConfig.getFatMax() * 100));
                }
            } else if (fatDeviation >= moderateDeviation) {
                if (macroRatio.getFatPercentage() < targetConfig.getFatMin()) {
                    suggestions.add(String.format("脂肪摄入略低（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getFatPercentage() * 100,
                            targetConfig.getFatMin() * 100,
                            targetConfig.getFatMax() * 100));
                } else {
                    suggestions.add(String.format("脂肪摄入略高（当前%.0f%%，目标范围%.0f%%-%.0f%%）",
                            macroRatio.getFatPercentage() * 100,
                            targetConfig.getFatMin() * 100,
                            targetConfig.getFatMax() * 100));
                }
            }
            
            if (!suggestions.isEmpty()) {
                feedback.append("建议：");
                feedback.append(String.join("；", suggestions));
                feedback.append("。");
            } else {
                feedback.append("宏量营养素比例良好：蛋白质");
                feedback.append(Math.round(macroRatio.getProteinPercentage() * 100));
                feedback.append("%，脂肪");
                feedback.append(Math.round(macroRatio.getFatPercentage() * 100));
                feedback.append("%，碳水");
                feedback.append(Math.round(macroRatio.getCarbohydratesPercentage() * 100));
                feedback.append("%，符合您的");
                feedback.append(getGoalText(goal));
                feedback.append("目标。");
            }
        }
        
        return feedback.toString();
    }

    private double calculateDeviation(double actual, double min, double max) {
        if (actual >= min && actual <= max) {
            return 0.0;
        }
        if (actual < min) {
            return min - actual;
        }
        return actual - max;
    }

    private String getGoalText(User.FitnessGoal goal) {
        return switch (goal) {
            case FAT_LOSS -> "减脂";
            case MUSCLE_GAIN -> "增肌";
            case BALANCED -> "均衡";
        };
    }

    public String checkGoalAlignment(MacroRatio macroRatio, User.FitnessGoal goal) {
        if (macroRatio == null) {
            return "无法评估目标匹配情况";
        }
        
        StringBuilder alignment = new StringBuilder();
        HealthScoreProperties.TargetConfig targetConfig = getTargetConfig(goal);
        
        alignment.append(getGoalText(goal)).append("目标：");
        
        boolean proteinGood = isWithinRange(macroRatio.getProteinPercentage(), 
                targetConfig.getProteinMin(), targetConfig.getProteinMax());
        boolean carbsGood = isWithinRange(macroRatio.getCarbohydratesPercentage(),
                targetConfig.getCarbsMin(), targetConfig.getCarbsMax());
        boolean fatGood = isWithinRange(macroRatio.getFatPercentage(),
                targetConfig.getFatMin(), targetConfig.getFatMax());
        
        if (goal == User.FitnessGoal.FAT_LOSS) {
            if (proteinGood) {
                alignment.append("蛋白质摄入充足，");
            } else if (macroRatio.getProteinPercentage() < targetConfig.getProteinMin()) {
                alignment.append("建议增加蛋白质摄入（目标范围").append(Math.round(targetConfig.getProteinMin() * 100)).append("%-").append(Math.round(targetConfig.getProteinMax() * 100)).append("%），");
            } else {
                alignment.append("蛋白质摄入偏高，");
            }
            
            if (carbsGood) {
                alignment.append("碳水控制良好。");
            } else if (macroRatio.getCarbohydratesPercentage() > targetConfig.getCarbsMax()) {
                alignment.append("建议减少碳水摄入（目标范围").append(Math.round(targetConfig.getCarbsMin() * 100)).append("%-").append(Math.round(targetConfig.getCarbsMax() * 100)).append("%）。");
            } else {
                alignment.append("碳水摄入偏低，可适当增加优质碳水。");
            }
        } else if (goal == User.FitnessGoal.MUSCLE_GAIN) {
            if (carbsGood) {
                alignment.append("碳水摄入充足，");
            } else if (macroRatio.getCarbohydratesPercentage() < targetConfig.getCarbsMin()) {
                alignment.append("建议增加碳水摄入（目标范围").append(Math.round(targetConfig.getCarbsMin() * 100)).append("%-").append(Math.round(targetConfig.getCarbsMax() * 100)).append("%），");
            } else {
                alignment.append("碳水摄入偏高，");
            }
            
            if (proteinGood) {
                alignment.append("蛋白质摄入良好，有助于肌肉生长。");
            } else if (macroRatio.getProteinPercentage() < targetConfig.getProteinMin()) {
                alignment.append("建议增加蛋白质摄入（目标范围").append(Math.round(targetConfig.getProteinMin() * 100)).append("%-").append(Math.round(targetConfig.getProteinMax() * 100)).append("%），有助于肌肉生长。");
            } else {
                alignment.append("蛋白质摄入偏高。");
            }
        } else {
            if (Math.abs(macroRatio.getProteinPercentage() - (targetConfig.getProteinMin() + targetConfig.getProteinMax()) / 2) < 0.05) {
                alignment.append("蛋白质比例适中，");
            } else if (macroRatio.getProteinPercentage() < targetConfig.getProteinMin()) {
                alignment.append("建议增加蛋白质摄入（目标范围").append(Math.round(targetConfig.getProteinMin() * 100)).append("%-").append(Math.round(targetConfig.getProteinMax() * 100)).append("%），");
            } else {
                alignment.append("蛋白质比例偏高，");
            }
            
            if (Math.abs(macroRatio.getCarbohydratesPercentage() - (targetConfig.getCarbsMin() + targetConfig.getCarbsMax()) / 2) < 0.05) {
                alignment.append("碳水比例适中，");
            } else if (macroRatio.getCarbohydratesPercentage() < targetConfig.getCarbsMin()) {
                alignment.append("建议增加碳水摄入（目标范围").append(Math.round(targetConfig.getCarbsMin() * 100)).append("%-").append(Math.round(targetConfig.getCarbsMax() * 100)).append("%），");
            } else {
                alignment.append("碳水比例偏高，");
            }
            
            if (fatGood) {
                alignment.append("脂肪比例适中。");
            } else if (macroRatio.getFatPercentage() < targetConfig.getFatMin()) {
                alignment.append("建议增加健康脂肪摄入（目标范围").append(Math.round(targetConfig.getFatMin() * 100)).append("%-").append(Math.round(targetConfig.getFatMax() * 100)).append("%）。");
            } else {
                alignment.append("脂肪比例偏高，建议控制。");
            }
        }
        
        return alignment.toString();
    }

    public List<FoodReplacement> generateReplacements(MealRecord mealRecord, User user) {
        Map<String, NutritionData> cache = batchLoadNutritionData(mealRecord);
        return generateReplacements(mealRecord, user, cache);
    }

    public List<FoodReplacement> generateReplacements(MealRecord mealRecord, User user, 
                                                         Map<String, NutritionData> nutritionCache) {
        List<FoodReplacement> replacements = new ArrayList<>();
        
        if (mealRecord == null || CollectionUtils.isEmpty(mealRecord.getItems())) {
            log.debug("没有用餐项目，返回空替换列表");
            return replacements;
        }
        
        if (user == null) {
            log.warn("用户信息为空，使用默认均衡目标");
            user = createDefaultUser();
        }
        
        Optional<ReplacementStrategy> strategyOpt = replacementStrategies.stream()
                .filter(s -> s.supports(user.getFitnessGoal()))
                .findFirst();
        
        if (strategyOpt.isEmpty()) {
            log.warn("未找到适配健身目标 {} 的替换策略", user.getFitnessGoal());
            return replacements;
        }
        
        ReplacementStrategy strategy = strategyOpt.get();
        log.debug("使用替换策略: {}", strategy.getClass().getSimpleName());
        
        Set<String> replacementFoods = new HashSet<>();
        for (MealItem item : mealRecord.getItems()) {
            String foodName = item.getFoodName();
            if (foodName == null || foodName.isEmpty()) {
                continue;
            }
            
            Optional<String> replacementOpt = strategy.getReplacementFood(foodName);
            if (replacementOpt.isEmpty() || replacementFoods.contains(foodName)) {
                continue;
            }
            
            String replacementFood = replacementOpt.get();
            replacementFoods.add(foodName);
            
            NutritionData originalData = nutritionCache.get(foodName);
            NutritionData replacementData = nutritionCache.get(replacementFood);
            
            if (originalData != null && replacementData != null) {
                NutritionDifference difference = new NutritionDifference(
                        roundToOneDecimal(replacementData.getCalories() - originalData.getCalories()),
                        roundToOneDecimal(replacementData.getProtein() - originalData.getProtein()),
                        roundToOneDecimal(replacementData.getFat() - originalData.getFat()),
                        roundToOneDecimal(replacementData.getCarbohydrates() - originalData.getCarbohydrates())
                );
                
                String reason = strategy.generateReason(originalData, replacementData);
                
                FoodReplacement replacement = new FoodReplacement();
                String originalNameCn = item.getFoodNameCn() != null ? item.getFoodNameCn() : foodName;
                String replacementNameCn = replacementData.getFoodNameCn() != null ? 
                        replacementData.getFoodNameCn() : replacementFood;
                
                replacement.setOriginalFood(originalNameCn);
                replacement.setReplacementFood(replacementNameCn);
                replacement.setReason(reason);
                replacement.setNutritionDifference(difference);
                
                replacements.add(replacement);
            }
        }
        
        return replacements;
    }

    private double roundToOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private HealthAnalysis createEmptyAnalysis() {
        HealthAnalysis analysis = new HealthAnalysis();
        analysis.setHealthScore(50.0);
        analysis.setFeedback("无法获取用餐信息");
        analysis.setGoalAlignment("目标匹配情况未知");
        analysis.setMacroRatio(new MacroRatio(0.0, 0.0, 0.0));
        analysis.setReplacements(Collections.emptyList());
        return analysis;
    }

    private User createDefaultUser() {
        User user = new User();
        user.setFitnessGoal(User.FitnessGoal.BALANCED);
        return user;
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

        public MacroRatio() {}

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

        public NutritionDifference() {}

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
