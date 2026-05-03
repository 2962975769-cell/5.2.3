package com.zhihuishiguang.controller;

import com.zhihuishiguang.dto.ApiResponse;
import com.zhihuishiguang.dto.FoodRecognitionResult;
import com.zhihuishiguang.entity.FoodRecognition;
import com.zhihuishiguang.entity.MealRecord;
import com.zhihuishiguang.entity.User;
import com.zhihuishiguang.service.FoodAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@RestController
@RequestMapping("/food")
@Tag(name = "食物分析", description = "食物识别、营养分析相关接口")
public class FoodAnalysisController {

    @Autowired
    private FoodAnalysisService foodAnalysisService;

    @PostMapping(value = "/recognize", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "识别食物图片", description = "上传食物图片进行识别和营养分析")
    public ApiResponse<FoodRecognitionResult> recognizeFood(
            @RequestParam("image") MultipartFile image,
            @RequestParam("openId") String openId,
            @RequestParam(value = "mealType", required = false) String mealType) {
        
        log.info("收到食物识别请求，用户: {}", openId);
        
        if (image == null || image.isEmpty()) {
            return ApiResponse.error("请上传图片");
        }
        
        MealRecord.MealType type = null;
        if (mealType != null && !mealType.isEmpty()) {
            try {
                type = MealRecord.MealType.valueOf(mealType.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("无效的用餐类型: {}", mealType);
            }
        }
        
        try {
            FoodRecognitionResult result = foodAnalysisService.analyzeFoodImage(image, openId, type);
            return ApiResponse.success("识别成功", result);
        } catch (Exception e) {
            log.error("食物识别失败", e);
            return ApiResponse.error("识别过程中发生错误: " + e.getMessage());
        }
    }

    @PostMapping(value = "/recognize-async", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "异步识别食物图片", description = "异步方式上传食物图片进行识别")
    public ApiResponse<Map<String, Object>> recognizeFoodAsync(
            @RequestParam("image") MultipartFile image,
            @RequestParam("openId") String openId,
            @RequestParam(value = "mealType", required = false) String mealType) {
        
        log.info("收到异步食物识别请求，用户: {}", openId);
        
        if (image == null || image.isEmpty()) {
            return ApiResponse.error("请上传图片");
        }
        
        MealRecord.MealType type = null;
        if (mealType != null && !mealType.isEmpty()) {
            try {
                type = MealRecord.MealType.valueOf(mealType.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.warn("无效的用餐类型: {}", mealType);
            }
        }
        
        CompletableFuture<FoodRecognitionResult> future = 
                foodAnalysisService.analyzeFoodImageAsync(image, openId, type);
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "识别任务已提交");
        response.put("status", "processing");
        
        return ApiResponse.success("异步识别已启动", response);
    }

    @GetMapping("/history")
    @Operation(summary = "获取识别历史", description = "获取用户的食物识别历史记录")
    public ApiResponse<List<FoodRecognition>> getRecognitionHistory(
            @RequestParam("openId") String openId,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        
        log.info("获取识别历史，用户: {}", openId);
        
        List<FoodRecognition> history = foodAnalysisService.getUserRecognitionHistory(openId, page, size);
        return ApiResponse.success(history);
    }

    @GetMapping("/meals")
    @Operation(summary = "获取用餐记录", description = "获取指定日期的用餐记录")
    public ApiResponse<List<MealRecord>> getMeals(
            @RequestParam("openId") String openId,
            @RequestParam(value = "date", required = false) 
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        
        if (date == null) {
            date = LocalDate.now();
        }
        
        log.info("获取用餐记录，用户: {}, 日期: {}", openId, date);
        
        List<MealRecord> meals = foodAnalysisService.getUserMealHistory(openId, date);
        return ApiResponse.success(meals);
    }

    @GetMapping("/weekly-report")
    @Operation(summary = "获取周健康报告", description = "获取用户近7天的健康饮食报告")
    public ApiResponse<Map<String, Object>> getWeeklyReport(@RequestParam("openId") String openId) {
        log.info("获取周健康报告，用户: {}", openId);
        
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(7);
        
        Map<String, Object> report = new HashMap<>();
        report.put("startDate", startDate);
        report.put("endDate", endDate);
        
        List<MealRecord> meals = foodAnalysisService.getUserMealHistory(openId, endDate);
        
        double totalCalories = meals.stream().mapToDouble(MealRecord::getTotalCalories).sum();
        double totalProtein = meals.stream().mapToDouble(MealRecord::getTotalProtein).sum();
        double totalFat = meals.stream().mapToDouble(MealRecord::getTotalFat).sum();
        double totalCarbs = meals.stream().mapToDouble(MealRecord::getTotalCarbohydrates).sum();
        
        report.put("totalCalories", totalCalories);
        report.put("totalProtein", totalProtein);
        report.put("totalFat", totalFat);
        report.put("totalCarbohydrates", totalCarbs);
        report.put("mealCount", meals.size());
        
        return ApiResponse.success(report);
    }
}
