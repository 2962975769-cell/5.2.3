package com.zhihuishiguang.service;

import com.zhihuishiguang.dto.FoodRecognitionResult;
import com.zhihuishiguang.entity.*;
import com.zhihuishiguang.repository.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class FoodAnalysisService {

    @Autowired
    private ImageCompressionService imageCompressionService;

    @Autowired
    private ImageRecognitionService imageRecognitionService;

    @Autowired
    private HealthRuleEngine healthRuleEngine;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FoodRecognitionRepository foodRecognitionRepository;

    @Autowired
    private NutritionDataRepository nutritionDataRepository;

    @Autowired
    private MealRecordRepository mealRecordRepository;

    @Transactional
    public FoodRecognitionResult analyzeFoodImage(MultipartFile image, String openId, MealRecord.MealType mealType) {
        log.info("开始分析食物图片，用户: {}, 用餐类型: {}", openId, mealType);
        
        User user = getOrCreateUser(openId);
        
        FoodRecognition recognition = new FoodRecognition();
        recognition.setUser(user);
        recognition.setStatus(FoodRecognition.RecognitionStatus.PROCESSING);
        foodRecognitionRepository.save(recognition);
        
        try {
            ImageCompressionService.CompressedImage compressedImage = imageCompressionService.compressImage(image);
            
            ImageRecognitionService.RecognitionResult result = imageRecognitionService.recognize(
                    image.getInputStream());
            
            if (result.isSuccess()) {
                recognition.setFoodName(result.getFoodName());
                recognition.setFoodNameCn(result.getFoodNameCn());
                recognition.setConfidence(result.getConfidence());
                recognition.setImagePath(compressedImage.getOriginalPath());
                recognition.setThumbnailPath(compressedImage.getThumbnailPath());
                recognition.setStatus(FoodRecognition.RecognitionStatus.COMPLETED);
                recognition.setCompletedAt(LocalDateTime.now());
                
                Optional<NutritionData> nutritionData = nutritionDataRepository.findByFoodName(result.getFoodName());
                
                FoodRecognitionResult response = buildRecognitionResult(recognition, nutritionData, user);
                
                if (mealType != null) {
                    addToMealRecord(user, recognition, nutritionData, mealType);
                }
                
                foodRecognitionRepository.save(recognition);
                log.info("食物识别成功: {}", result.getFoodNameCn());
                
                return response;
            } else {
                recognition.setStatus(FoodRecognition.RecognitionStatus.FAILED);
                recognition.setErrorMessage("无法识别食物");
                foodRecognitionRepository.save(recognition);
                );
                
                FoodRecognitionResult response = new FoodRecognitionResult();
                response.setRecognitionId(recognition.getId());
                response.setStatus("FAILED");
                response.setMessage("无法识别该食物，请尝试重新拍摄");
                
                log.warn("食物识别失败");
                return response;
            }
            
        } catch (Exception e) {
            log.error("食物分析失败", e);
            recognition.setStatus(FoodRecognition.RecognitionStatus.FAILED);
            recognition.setErrorMessage(e.getMessage());
            foodRecognitionRepository.save(recognition);
            
            FoodRecognitionResult response = new FoodRecognitionResult();
            response.setRecognitionId(recognition.getId());
            response.setStatus("ERROR");
            response.setMessage("分析过程中发生错误");
            
            return response;
        }
    }

    @Async("imageRecognitionExecutor")
    public CompletableFuture<FoodRecognitionResult> analyzeFoodImageAsync(MultipartFile image, String openId, MealRecord.MealType mealType) {
        return CompletableFuture.completedFuture(analyzeFoodImage(image, openId, mealType));
    }

    @Cacheable(value = "nutritionData", key = "#foodName")
    public Optional<NutritionData> getNutritionData(String foodName) {
        return nutritionDataRepository.findByFoodName(foodName);
    }

    public User getOrCreateUser(String openId) {
        Optional<User> existingUser = userRepository.findByOpenId(openId);
        if (existingUser.isPresent()) {
            return existingUser.get();
        }
        
        User newUser = new User();
        newUser.setOpenId(openId);
        newUser.setFitnessGoal(User.FitnessGoal.BALANCED);
        
        return userRepository.save(newUser);
    }

    private FoodRecognitionResult buildRecognitionResult(FoodRecognition recognition, 
                                                          Optional<NutritionData> nutritionData,
                                                          User user) {
        FoodRecognitionResult result = new FoodRecognitionResult();
        result.setRecognitionId(recognition.getId());
        result.setFoodName(recognition.getFoodName());
        result.setFoodNameCn(recognition.getFoodNameCn());
        result.setConfidence(recognition.getConfidence());
        result.setStatus(recognition.getStatus().name());
        result.setImagePath(recognition.getImagePath());
        result.setThumbnailPath(recognition.getThumbnailPath());
        result.setCreatedAt(recognition.getCreatedAt());
        result.setCompletedAt(recognition.getCompletedAt());
        
        if (nutritionData.isPresent()) {
            NutritionData data = nutritionData.get();
            
            FoodRecognitionResult.NutritionInfo nutritionInfo = new FoodRecognitionResult.NutritionInfo();
            nutritionInfo.setCalories(data.getCalories());
            nutritionInfo.setProtein(data.getProtein());
            nutritionInfo.setFat(data.getFat());
            nutritionInfo.setCarbohydrates(data.getCarbohydrates());
            nutritionInfo.setFiber(data.getFiber());
            nutritionInfo.setServingUnit(data.getServingUnit());
            nutritionInfo.setServingSize(data.getServingSize());
            nutritionInfo.setFoodCategory(data.getFoodCategory());
            nutritionInfo.setHealthRating(data.getHealthRating() != null ? data.getHealthRating().name() : null);
            
            result.setNutritionInfo(nutritionInfo);
            
            HealthRuleEngine.MacroRatio macroRatio = healthRuleEngine.calculateMacroRatio(
                    data.getProtein(), data.getFat(), data.getCarbohydrates()
            );
            
            FoodRecognitionResult.MacroRatio resultMacroRatio = new FoodRecognitionResult.MacroRatio();
            resultMacroRatio.setProteinPercentage(macroRatio.getProteinPercentage());
            resultMacroRatio.setFatPercentage(macroRatio.getFatPercentage());
            resultMacroRatio.setCarbohydratesPercentage(macroRatio.getCarbohydratesPercentage());
            
            FoodRecognitionResult.HealthAnalysis healthAnalysis = new FoodRecognitionResult.HealthAnalysis();
            healthAnalysis.setMacroRatio(resultMacroRatio);
            healthAnalysis.setGoalAlignment(healthRuleEngine.checkGoalAlignment(macroRatio, user.getFitnessGoal()));
            
            double healthScore = calculateSimpleHealthScore(data, user, macroRatio);
            healthAnalysis.setHealthScore(healthScore);
            healthAnalysis.setFeedback(healthRuleEngine.generateFeedback(healthScore, macroRatio, user));
            
            result.setHealthAnalysis(healthAnalysis);
        }
        
        return result;
    }

    private double calculateSimpleHealthScore(NutritionData data, User user, HealthRuleEngine.MacroRatio macroRatio) {
        double score = 50.0;
        
        if (data.getHealthRating() != null) {
            switch (data.getHealthRating()) {
                case EXCELLENT:
                    score = 90.0;
                    break;
                case GOOD:
                    score = 75.0;
                    break;
                case FAIR:
                    score = 50.0;
                    break;
                case POOR:
                    score = 30.0;
                    break;
            }
        }
        
        double macroScore = healthRuleEngine.evaluateMacroRatio(macroRatio, user.getFitnessGoal());
        score = (score * 0.7) + (macroScore * 0.3);
        
        return Math.round(score * 10.0) / 10.0;
    }

    private void addToMealRecord(User user, FoodRecognition recognition, 
                                  Optional<NutritionData> nutritionData, 
                                  MealRecord.MealType mealType) {
        LocalDate today = LocalDate.now();
        
        Optional<MealRecord> existingRecord = mealRecordRepository.findByUserIdAndMealDateAndMealType(
                user.getId(), today, mealType
        );
        
        MealRecord mealRecord;
        if (existingRecord.isPresent()) {
            mealRecord = existingRecord.get();
        } else {
            mealRecord = new MealRecord();
            mealRecord.setUser(user);
            mealRecord.setMealDate(today);
            mealRecord.setMealType(mealType);
        }
        
        MealItem mealItem = new MealItem();
        mealItem.setFoodRecognition(recognition);
        mealItem.setFoodName(recognition.getFoodName());
        mealItem.setFoodNameCn(recognition.getFoodNameCn());
        mealItem.setQuantity(1.0);
        mealItem.setUnit("份");
        mealItem.setImagePath(recognition.getImagePath());
        
        if (nutritionData.isPresent()) {
            NutritionData data = nutritionData.get();
            mealItem.setCalories(data.getCalories());
            mealItem.setProtein(data.getProtein());
            mealItem.setFat(data.getFat());
            mealItem.setCarbohydrates(data.getCarbohydrates());
            mealItem.setFiber(data.getFiber());
        } else {
            mealItem.setCalories(0.0);
            mealItem.setProtein(0.0);
            mealItem.setFat(0.0);
            mealItem.setCarbohydrates(0.0);
        }
        
        mealRecord.addItem(mealItem);
        mealRecordRepository.save(mealRecord);
        
        log.info("已添加到用餐记录: {} - {}", mealType, recognition.getFoodNameCn());
    }

    public List<FoodRecognition> getUserRecognitionHistory(String openId, int page, int size) {
        Optional<User> user = userRepository.findByOpenId(openId);
        if (user.isEmpty()) {
            return new ArrayList<>();
        }
        
        return foodRecognitionRepository.findByUserIdOrderByCreatedAtDesc(
                user.get().getId(), 
                org.springframework.data.domain.PageRequest.of(page, size)
        ).getContent();
    }

    public List<MealRecord> getUserMealHistory(String openId, LocalDate date) {
        Optional<User> user = userRepository.findByOpenId(openId);
        if (user.isEmpty()) {
            return new ArrayList<>();
        }
        
        return mealRecordRepository.findByUserIdAndMealDateOrderByMealType(user.get().getId(), date);
    }

    public User updateUserFitnessGoal(String openId, User.FitnessGoal goal) {
        Optional<User> user = userRepository.findByOpenId(openId);
        if (user.isEmpty()) {
            return getOrCreateUser(openId);
        }
        
        User existingUser = user.get();
        existingUser.setFitnessGoal(goal);
        return userRepository.save(existingUser);
    }
}
