package com.zhihuishiguang.controller;

import com.zhihuishiguang.dto.ApiResponse;
import com.zhihuishiguang.entity.User;
import com.zhihuishiguang.repository.UserRepository;
import com.zhihuishiguang.service.FoodAnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/user")
@Tag(name = "用户管理", description = "用户信息管理相关接口")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FoodAnalysisService foodAnalysisService;

    @GetMapping("/info")
    @Operation(summary = "获取用户信息", description = "根据openId获取用户信息")
    public ApiResponse<User> getUserInfo(@RequestParam("openId") String openId) {
        log.info("获取用户信息: {}", openId);
        
        Optional<User> user = userRepository.findByOpenId(openId);
        if (user.isPresent()) {
            return ApiResponse.success(user.get());
        } else {
            User newUser = foodAnalysisService.getOrCreateUser(openId);
            return ApiResponse.success("用户已创建", newUser);
        }
    }

    @PostMapping("/goal")
    @Operation(summary = "更新健身目标", description = "更新用户的健身目标（减脂、增肌、均衡）")
    public ApiResponse<User> updateFitnessGoal(
            @RequestParam("openId") String openId,
            @RequestParam("goal") String goal) {
        
        log.info("更新用户健身目标: {} -> {}", openId, goal);
        
        User.FitnessGoal fitnessGoal;
        try {
            fitnessGoal = User.FitnessGoal.valueOf(goal.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ApiResponse.error("无效的健身目标: " + goal);
        }
        
        User user = foodAnalysisService.updateUserFitnessGoal(openId, fitnessGoal);
        return ApiResponse.success("健身目标已更新", user);
    }

    @PutMapping("/profile")
    @Operation(summary = "更新用户资料", description = "更新用户的个人资料信息")
    public ApiResponse<User> updateProfile(
            @RequestParam("openId") String openId,
            @RequestParam(value = "nickname", required = false) String nickname,
            @RequestParam(value = "avatar", required = false) String avatar,
            @RequestParam(value = "age", required = false) Integer age,
            @RequestParam(value = "gender", required = false) String gender,
            @RequestParam(value = "height", required = false) Double height,
            @RequestParam(value = "weight", required = false) Double weight,
            @RequestParam(value = "targetWeight", required = false) Double targetWeight) {
        
        log.info("更新用户资料: {}", openId);
        
        Optional<User> userOpt = userRepository.findByOpenId(openId);
        if (userOpt.isEmpty()) {
            return ApiResponse.error("用户不存在");
        }
        
        User user = userOpt.get();
        
        if (nickname != null) user.setNickname(nickname);
        if (avatar != null) user.setAvatar(avatar);
        if (age != null) user.setAge(age);
        if (gender != null) {
            try {
                user.setGender(User.Gender.valueOf(gender.toUpperCase()));
            } catch (IllegalArgumentException e) {
                log.warn("无效的性别: {}", gender);
            }
        }
        if (height != null) user.setHeight(height);
        if (weight != null) user.setWeight(weight);
        if (targetWeight != null) user.setTargetWeight(targetWeight);
        
        User updatedUser = userRepository.save(user);
        return ApiResponse.success("资料已更新", updatedUser);
    }

    @GetMapping("/goals")
    @Operation(summary = "获取健身目标列表", description = "获取所有可选的健身目标选项")
    public ApiResponse<Map<String, Object>> getFitnessGoals() {
        Map<String, Object> result = new HashMap<>();
        
        Map<String, String> goals = new HashMap<>();
        goals.put("FAT_LOSS", "减脂");
        goals.put("MUSCLE_GAIN", "增肌");
        goals.put("BALANCED", "均衡");
        
        result.put("goals", goals);
        
        Map<String, String> descriptions = new HashMap<>();
        descriptions.put("FAT_LOSS", "高蛋白、低碳水，适合减脂人群");
        descriptions.put("MUSCLE_GAIN", "高蛋白、高碳水，适合增肌人群");
        descriptions.put("BALANCED", "均衡营养，适合一般健康人群");
        
        result.put("descriptions", descriptions);
        
        return ApiResponse.success(result);
    }
}
