package com.zhihuishiguang.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "health.score")
public class HealthScoreProperties {

    private RatingWeights ratingWeights = new RatingWeights();
    private MacroWeights macroWeights = new MacroWeights();
    private SodiumConfig sodium = new SodiumConfig();
    private MacroTargets macroTargets = new MacroTargets();
    private FeedbackConfig feedback = new FeedbackConfig();

    @Data
    public static class RatingWeights {
        private double excellent = 8.0;
        private double good = 4.0;
        private double fair = 0.0;
        private double poor = -5.0;
    }

    @Data
    public static class MacroWeights {
        private double foodRatingWeight = 0.6;
        private double macroRatioWeight = 0.4;
        private double afterMacroWeight = 0.85;
        private double sodiumWeight = 0.15;
    }

    @Data
    public static class SodiumConfig {
        private double dailyLimit = 2300.0;
        private double excellentLimit = 1.0;
        private double goodLimit = 1.5;
        private double fairLimit = 2.0;
        private double excellentScore = 100.0;
        private double goodScore = 70.0;
        private double fairScore = 40.0;
        private double poorScore = 10.0;
    }

    @Data
    public static class MacroTargets {
        private TargetConfig fatLoss = new TargetConfig(0.30, 0.40, 0.25, 0.35, 0.25, 0.35);
        private TargetConfig muscleGain = new TargetConfig(0.25, 0.35, 0.40, 0.55, 0.15, 0.25);
        private TargetConfig balanced = new TargetConfig(0.20, 0.30, 0.40, 0.50, 0.25, 0.35);
        private double baseScore = 50.0;
        private double proteinReward = 20.0;
        private double carbsReward = 20.0;
        private double fatReward = 10.0;
    }

    @Data
    public static class TargetConfig {
        private double proteinMin;
        private double proteinMax;
        private double carbsMin;
        private double carbsMax;
        private double fatMin;
        private double fatMax;

        public TargetConfig() {}

        public TargetConfig(double proteinMin, double proteinMax, double carbsMin, double carbsMax, double fatMin, double fatMax) {
            this.proteinMin = proteinMin;
            this.proteinMax = proteinMax;
            this.carbsMin = carbsMin;
            this.carbsMax = carbsMax;
            this.fatMin = fatMin;
            this.fatMax = fatMax;
        }
    }

    @Data
    public static class FeedbackConfig {
        private double excellentThreshold = 80.0;
        private double goodThreshold = 60.0;
        private double fairThreshold = 40.0;
        private double severeDeviation = 0.15;
        private double moderateDeviation = 0.10;
        private double mildDeviation = 0.05;
    }
}
