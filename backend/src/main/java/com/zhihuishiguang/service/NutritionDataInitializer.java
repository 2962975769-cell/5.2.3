package com.zhihuishiguang.service;

import com.zhihuishiguang.entity.NutritionData;
import com.zhihuishiguang.repository.NutritionDataRepository;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class NutritionDataInitializer {

    @Autowired
    private NutritionDataRepository nutritionDataRepository;

    @PostConstruct
    @Transactional
    public void init() {
        log.info("开始初始化营养素数据库...");
        
        if (nutritionDataRepository.count() > 0) {
            log.info("营养素数据库已存在，跳过初始化");
            return;
        }
        
        List<NutritionData> nutritionDataList = createNutritionData();
        nutritionDataRepository.saveAll(nutritionDataList);
        
        log.info("营养素数据库初始化完成，共加载 {} 条记录", nutritionDataList.size());
    }

    private List<NutritionData> createNutritionData() {
        List<NutritionData> list = new ArrayList<>();
        
        list.add(createNutritionData("apple_pie", "苹果派", 350.0, 3.5, 16.0, 48.0, 2.0, 250.0, 25.0, "片", 100.0, "甜点", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("baby_back_ribs", "烤肋排", 380.0, 28.0, 28.0, 0.0, 0.0, 420.0, 0.0, "份", 150.0, "肉类", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("beef_carpaccio", "生牛肉片", 180.0, 22.0, 10.0, 1.0, 0.0, 280.0, 0.0, "份", 100.0, "肉类", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("beef_tartare", "牛肉塔塔", 220.0, 18.0, 15.0, 2.0, 0.0, 320.0, 1.0, "份", 100.0, "肉类", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("beet_salad", "甜菜沙拉", 150.0, 3.0, 8.0, 18.0, 4.0, 200.0, 10.0, "份", 150.0, "沙拉", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("breakfast_burrito", "早餐卷饼", 420.0, 18.0, 22.0, 38.0, 3.0, 850.0, 3.0, "个", 200.0, "墨西哥菜", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("caesar_salad", "凯撒沙拉", 280.0, 8.0, 24.0, 10.0, 3.0, 380.0, 3.0, "份", 200.0, "沙拉", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("cheesecake", "芝士蛋糕", 400.0, 5.0, 28.0, 32.0, 0.5, 280.0, 28.0, "片", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("chicken_curry", "咖喱鸡", 350.0, 25.0, 18.0, 22.0, 2.0, 520.0, 6.0, "份", 200.0, "印度菜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("chicken_wings", "鸡翅", 320.0, 18.0, 25.0, 5.0, 0.0, 650.0, 0.0, "份", 100.0, "肉类", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("chocolate_cake", "巧克力蛋糕", 450.0, 5.0, 25.0, 55.0, 2.0, 320.0, 45.0, "片", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("chocolate_mousse", "巧克力慕斯", 380.0, 4.0, 28.0, 35.0, 1.0, 120.0, 32.0, "份", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("club_sandwich", "俱乐部三明治", 520.0, 28.0, 25.0, 45.0, 4.0, 850.0, 6.0, "个", 250.0, "三明治", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("creme_brulee", "焦糖布丁", 420.0, 4.0, 32.0, 32.0, 0.0, 110.0, 32.0, "份", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("cup_cakes", "纸杯蛋糕", 400.0, 4.0, 18.0, 58.0, 1.0, 280.0, 48.0, "个", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("donuts", "甜甜圈", 450.0, 4.0, 25.0, 52.0, 1.0, 320.0, 28.0, "个", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("dumplings", "饺子", 280.0, 12.0, 12.0, 32.0, 2.0, 580.0, 2.0, "份", 150.0, "中餐", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("edamame", "毛豆", 120.0, 11.0, 5.0, 10.0, 5.0, 10.0, 2.0, "份", 100.0, "豆类", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("eggs_benedict", "班尼迪克蛋", 520.0, 22.0, 38.0, 25.0, 2.0, 780.0, 3.0, "份", 200.0, "早餐", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("filet_mignon", "菲力牛排", 280.0, 32.0, 16.0, 0.0, 0.0, 68.0, 0.0, "份", 150.0, "肉类", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("fish_and_chips", "炸鱼薯条", 620.0, 22.0, 32.0, 58.0, 3.0, 780.0, 2.0, "份", 300.0, "英式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("french_fries", "法式薯条", 320.0, 4.0, 15.0, 42.0, 4.0, 210.0, 0.0, "份", 100.0, "小吃", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("french_toast", "法式吐司", 450.0, 12.0, 25.0, 48.0, 2.0, 380.0, 18.0, "份", 150.0, "早餐", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("fried_calamari", "炸鱿鱼圈", 280.0, 18.0, 15.0, 12.0, 0.0, 520.0, 1.0, "份", 100.0, "海鲜", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("fried_rice", "炒饭", 350.0, 8.0, 12.0, 52.0, 2.0, 580.0, 2.0, "份", 200.0, "中餐", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("frozen_yogurt", "冻酸奶", 180.0, 5.0, 3.0, 35.0, 0.5, 85.0, 28.0, "份", 150.0, "甜点", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("garlic_bread", "蒜蓉面包", 320.0, 8.0, 15.0, 38.0, 2.0, 420.0, 3.0, "份", 100.0, "面包", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("greek_salad", "希腊沙拉", 150.0, 5.0, 12.0, 8.0, 3.0, 280.0, 4.0, "份", 200.0, "沙拉", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("grilled_cheese_sandwich", "烤芝士三明治", 480.0, 18.0, 28.0, 38.0, 2.0, 780.0, 6.0, "个", 150.0, "三明治", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("grilled_salmon", "烤三文鱼", 220.0, 25.0, 12.0, 0.0, 0.0, 55.0, 0.0, "份", 150.0, "海鲜", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("guacamole", "鳄梨酱", 150.0, 2.0, 12.0, 8.0, 5.0, 7.0, 0.5, "份", 100.0, "墨西哥菜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("gyoza", "煎饺", 250.0, 10.0, 12.0, 28.0, 1.0, 420.0, 2.0, "份", 150.0, "日式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("hamburger", "汉堡包", 550.0, 25.0, 32.0, 42.0, 3.0, 1050.0, 8.0, "个", 200.0, "美式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("hot_and_sour_soup", "酸辣汤", 120.0, 5.0, 6.0, 12.0, 1.0, 850.0, 3.0, "份", 250.0, "中餐", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("hot_dog", "热狗", 450.0, 15.0, 28.0, 32.0, 1.0, 1100.0, 6.0, "个", 150.0, "美式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("ice_cream", "冰淇淋", 270.0, 4.0, 15.0, 32.0, 0.5, 85.0, 28.0, "份", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("lasagna", "千层面", 480.0, 22.0, 28.0, 35.0, 3.0, 780.0, 8.0, "份", 250.0, "意式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("macaroni_and_cheese", "芝士通心粉", 520.0, 18.0, 28.0, 48.0, 2.0, 780.0, 8.0, "份", 200.0, "意式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("macarons", "马卡龙", 500.0, 5.0, 25.0, 65.0, 1.0, 35.0, 48.0, "份", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("miso_soup", "味噌汤", 85.0, 5.0, 3.0, 8.0, 1.0, 650.0, 2.0, "份", 250.0, "日式", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("mussels", "贻贝", 170.0, 24.0, 6.0, 5.0, 0.0, 280.0, 0.0, "份", 100.0, "海鲜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("nachos", "墨西哥玉米片", 420.0, 12.0, 25.0, 38.0, 4.0, 520.0, 2.0, "份", 150.0, "墨西哥菜", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("omelette", "煎蛋卷", 250.0, 18.0, 18.0, 3.0, 0.0, 320.0, 1.0, "份", 150.0, "早餐", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("onion_rings", "洋葱圈", 320.0, 4.0, 18.0, 38.0, 2.0, 420.0, 3.0, "份", 100.0, "小吃", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("oysters", "牡蛎", 65.0, 8.0, 2.0, 3.0, 0.0, 85.0, 0.0, "份", 100.0, "海鲜", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("pad_thai", "泰式炒河粉", 420.0, 15.0, 18.0, 52.0, 2.0, 720.0, 8.0, "份", 200.0, "泰式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("paella", "海鲜饭", 380.0, 18.0, 15.0, 45.0, 2.0, 680.0, 3.0, "份", 200.0, "西班牙菜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("pancakes", "煎饼", 350.0, 8.0, 12.0, 58.0, 1.0, 580.0, 12.0, "份", 150.0, "早餐", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("panna_cotta", "意式奶冻", 320.0, 4.0, 22.0, 28.0, 0.0, 65.0, 22.0, "份", 100.0, "甜点", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("peking_duck", "北京烤鸭", 520.0, 28.0, 42.0, 5.0, 0.0, 620.0, 2.0, "份", 150.0, "中餐", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("pho", "越南河粉", 350.0, 18.0, 12.0, 45.0, 2.0, 1280.0, 3.0, "份", 300.0, "越南菜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("pizza", "披萨", 550.0, 22.0, 28.0, 52.0, 3.0, 850.0, 8.0, "片", 150.0, "意式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("pork_chop", "猪排", 320.0, 28.0, 22.0, 0.0, 0.0, 65.0, 0.0, "份", 150.0, "肉类", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("poutine", "肉汁薯条", 620.0, 18.0, 38.0, 52.0, 3.0, 850.0, 2.0, "份", 200.0, "加拿大", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("prime_rib", "上等肋排", 520.0, 42.0, 38.0, 0.0, 0.0, 95.0, 0.0, "份", 200.0, "肉类", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("pulled_pork_sandwich", "手撕猪肉三明治", 520.0, 28.0, 28.0, 42.0, 3.0, 850.0, 8.0, "个", 200.0, "美式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("ramen", "拉面", 450.0, 18.0, 18.0, 55.0, 3.0, 1150.0, 6.0, "份", 300.0, "日式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("ravioli", "意大利饺", 380.0, 15.0, 18.0, 42.0, 2.0, 420.0, 3.0, "份", 200.0, "意式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("red_velvet_cake", "红丝绒蛋糕", 480.0, 5.0, 28.0, 52.0, 1.0, 320.0, 42.0, "片", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("risotto", "烩饭", 350.0, 8.0, 12.0, 55.0, 2.0, 680.0, 3.0, "份", 200.0, "意式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("samosa", "咖喱角", 220.0, 5.0, 12.0, 25.0, 2.0, 280.0, 2.0, "个", 50.0, "印度菜", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("sashimi", "生鱼片", 180.0, 22.0, 8.0, 0.0, 0.0, 45.0, 0.0, "份", 100.0, "海鲜", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("scallops", "扇贝", 85.0, 14.0, 2.0, 2.0, 0.0, 165.0, 0.0, "份", 100.0, "海鲜", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("seaweed_salad", "海藻沙拉", 85.0, 3.0, 4.0, 10.0, 3.0, 280.0, 2.0, "份", 100.0, "日式", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("shrimp_and_grits", "虾仁玉米粥", 380.0, 22.0, 18.0, 32.0, 2.0, 580.0, 2.0, "份", 200.0, "美式南部", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("spaghetti_bolognese", "意大利肉酱面", 480.0, 22.0, 18.0, 58.0, 3.0, 720.0, 8.0, "份", 250.0, "意式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("spaghetti_carbonara", "卡邦尼意面", 520.0, 22.0, 28.0, 42.0, 2.0, 780.0, 3.0, "份", 200.0, "意式", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("spring_rolls", "春卷", 180.0, 5.0, 10.0, 22.0, 2.0, 280.0, 3.0, "份", 100.0, "中餐", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("steak", "牛排", 320.0, 32.0, 20.0, 0.0, 0.0, 68.0, 0.0, "份", 150.0, "肉类", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("strawberry_shortcake", "草莓松饼", 420.0, 5.0, 22.0, 52.0, 3.0, 280.0, 32.0, "份", 150.0, "甜点", NutritionData.HealthRating.FAIR));
        list.add(createNutritionData("sushi", "寿司", 280.0, 12.0, 5.0, 48.0, 2.0, 380.0, 6.0, "份", 150.0, "日式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("tacos", "墨西哥卷饼", 380.0, 18.0, 22.0, 32.0, 4.0, 520.0, 3.0, "个", 150.0, "墨西哥菜", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("takoyaki", "章鱼小丸子", 220.0, 8.0, 12.0, 22.0, 1.0, 420.0, 2.0, "份", 100.0, "日式", NutritionData.HealthRating.GOOD));
        list.add(createNutritionData("tiramisu", "提拉米苏", 450.0, 5.0, 32.0, 35.0, 1.0, 145.0, 28.0, "份", 100.0, "甜点", NutritionData.HealthRating.POOR));
        list.add(createNutritionData("tuna_tartare", "金枪鱼塔塔", 150.0, 22.0, 5.0, 3.0, 0.0, 165.0, 0.5, "份", 100.0, "海鲜", NutritionData.HealthRating.EXCELLENT));
        list.add(createNutritionData("waffles", "华夫饼", 420.0, 8.0, 18.0, 55.0, 2.0, 720.0, 15.0, "份", 150.0, "早餐", NutritionData.HealthRating.FAIR));
        
        return list;
    }

    private NutritionData createNutritionData(String foodName, String foodNameCn, 
                                                double calories, double protein, double fat, 
                                                double carbohydrates, double fiber, double sodium, 
                                                double sugar, String servingUnit, double servingSize,
                                                String foodCategory, NutritionData.HealthRating healthRating) {
        NutritionData data = new NutritionData();
        data.setFoodName(foodName);
        data.setFoodNameCn(foodNameCn);
        data.setCalories(calories);
        data.setProtein(protein);
        data.setFat(fat);
        data.setCarbohydrates(carbohydrates);
        data.setFiber(fiber);
        data.setSodium(sodium);
        data.setSugar(sugar);
        data.setServingUnit(servingUnit);
        data.setServingSize(servingSize);
        data.setFoodCategory(foodCategory);
        data.setHealthRating(healthRating);
        return data;
    }
}
