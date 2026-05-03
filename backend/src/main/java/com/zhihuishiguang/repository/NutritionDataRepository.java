package com.zhihuishiguang.repository;

import com.zhihuishiguang.entity.NutritionData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface NutritionDataRepository extends JpaRepository<NutritionData, Long> {
    Optional<NutritionData> findByFoodName(String foodName);
    Optional<NutritionData> findByFoodNameCn(String foodNameCn);
    
    @Query("SELECT n FROM NutritionData n WHERE n.foodName IN :foodNames")
    List<NutritionData> findByFoodNameIn(Collection<String> foodNames);
    
    @Query("SELECT n FROM NutritionData n WHERE n.foodName LIKE %?1% OR n.foodNameCn LIKE %?1%")
    List<NutritionData> searchByKeyword(String keyword);
    
    List<NutritionData> findByFoodCategory(String foodCategory);
    
    @Query("SELECT n FROM NutritionData n WHERE n.healthRating = ?1")
    List<NutritionData> findByHealthRating(NutritionData.HealthRating healthRating);
}
