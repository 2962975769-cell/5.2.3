package com.zhihuishiguang.repository;

import com.zhihuishiguang.entity.MealRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface MealRecordRepository extends JpaRepository<MealRecord, Long> {
    List<MealRecord> findByUserIdAndMealDateOrderByMealType(Long userId, LocalDate mealDate);
    
    Optional<MealRecord> findByUserIdAndMealDateAndMealType(Long userId, LocalDate mealDate, MealRecord.MealType mealType);
    
    Page<MealRecord> findByUserIdOrderByMealDateDesc(Long userId, Pageable pageable);
    
    @Query("SELECT m FROM MealRecord m WHERE m.userId = :userId AND m.mealDate BETWEEN :startDate AND :endDate ORDER BY m.mealDate")
    List<MealRecord> findByUserIdAndDateRange(@Param("userId") Long userId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
    
    @Query("SELECT SUM(m.totalCalories) FROM MealRecord m WHERE m.userId = :userId AND m.mealDate = :date")
    Double sumCaloriesByUserIdAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);
    
    @Query("SELECT SUM(m.totalProtein) FROM MealRecord m WHERE m.userId = :userId AND m.mealDate = :date")
    Double sumProteinByUserIdAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);
    
    @Query("SELECT SUM(m.totalFat) FROM MealRecord m WHERE m.userId = :userId AND m.mealDate = :date")
    Double sumFatByUserIdAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);
    
    @Query("SELECT SUM(m.totalCarbohydrates) FROM MealRecord m WHERE m.userId = :userId AND m.mealDate = :date")
    Double sumCarbohydratesByUserIdAndDate(@Param("userId") Long userId, @Param("date") LocalDate date);
}
