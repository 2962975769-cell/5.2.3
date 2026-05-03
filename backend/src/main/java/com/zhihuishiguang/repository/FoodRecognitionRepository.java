package com.zhihuishiguang.repository;

import com.zhihuishiguang.entity.FoodRecognition;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FoodRecognitionRepository extends JpaRepository<FoodRecognition, Long> {
    Page<FoodRecognition> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
    List<FoodRecognition> findByUserIdAndStatusOrderByCreatedAtDesc(Long userId, FoodRecognition.RecognitionStatus status);
    long countByFoodName(String foodName);
}
