package com.zhihuishiguang.service;

import ai.djl.MalformedModelException;
import ai.djl.inference.Predictor;
import ai.djl.modality.Classifications;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.ImageFactory;
import ai.djl.modality.cv.transform.Resize;
import ai.djl.modality.cv.transform.ToTensor;
import ai.djl.modality.cv.translator.ImageClassificationTranslator;
import ai.djl.repository.zoo.ModelNotFoundException;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.translate.TranslateException;
import ai.djl.translate.Translator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
public class ImageRecognitionService {

    @Autowired
    private ZooModel<?, ?> foodModel;

    @Value("${djl.model.food101.input-height:224}")
    private int inputHeight;

    @Value("${djl.model.food101.input-width:224}")
    private int inputWidth;

    @Value("${djl.model.food101.threshold:0.5}")
    private double threshold;

    private Predictor<Image, Classifications> predictor;
    
    private static final Map<String, String> FOOD_NAME_MAPPING = new HashMap<>();
    
    static {
        FOOD_NAME_MAPPING.put("apple_pie", "苹果派");
        FOOD_NAME_MAPPING.put("baby_back_ribs", "烤肋排");
        FOOD_NAME_MAPPING.put("baklava", "巴克拉瓦");
        FOOD_NAME_MAPPING.put("beef_carpaccio", "生牛肉片");
        FOOD_NAME_MAPPING.put("beef_tartare", "牛肉塔塔");
        FOOD_NAME_MAPPING.put("beet_salad", "甜菜沙拉");
        FOOD_NAME_MAPPING.put("beignets", "贝涅饼");
        FOOD_NAME_MAPPING.put("bibimbap", "石锅拌饭");
        FOOD_NAME_MAPPING.put("bread_pudding", "面包布丁");
        FOOD_NAME_MAPPING.put("breakfast_burrito", "早餐卷饼");
        FOOD_NAME_MAPPING.put("bruschetta", "意式烤面包");
        FOOD_NAME_MAPPING.put("caesar_salad", "凯撒沙拉");
        FOOD_NAME_MAPPING.put("cannoli", "奶油甜馅煎饼卷");
        FOOD_NAME_MAPPING.put("caprese_salad", "卡普雷塞沙拉");
        FOOD_NAME_MAPPING.put("carrot_cake", "胡萝卜蛋糕");
        FOOD_NAME_MAPPING.put("ceviche", "酸橘汁腌鱼");
        FOOD_NAME_MAPPING.put("cheesecake", "芝士蛋糕");
        FOOD_NAME_MAPPING.put("cheese_plate", "奶酪拼盘");
        FOOD_NAME_MAPPING.put("chicken_curry", "咖喱鸡");
        FOOD_NAME_MAPPING.put("chicken_quesadilla", "鸡肉墨西哥卷");
        FOOD_NAME_MAPPING.put("chicken_wings", "鸡翅");
        FOOD_NAME_MAPPING.put("chocolate_cake", "巧克力蛋糕");
        FOOD_NAME_MAPPING.put("chocolate_mousse", "巧克力慕斯");
        FOOD_NAME_MAPPING.put("churros", "吉事果");
        FOOD_NAME_MAPPING.put("clam_chowder", "蛤蜊浓汤");
        FOOD_NAME_MAPPING.put("club_sandwich", "俱乐部三明治");
        FOOD_NAME_MAPPING.put("crab_cakes", "蟹饼");
        FOOD_NAME_MAPPING.put("creme_brulee", "焦糖布丁");
        FOOD_NAME_MAPPING.put("croque_madame", "火腿芝士三明治");
        FOOD_NAME_MAPPING.put("cup_cakes", "纸杯蛋糕");
        FOOD_NAME_MAPPING.put("deviled_eggs", "魔鬼蛋");
        FOOD_NAME_MAPPING.put("donuts", "甜甜圈");
        FOOD_NAME_MAPPING.put("dumplings", "饺子");
        FOOD_NAME_MAPPING.put("edamame", "毛豆");
        FOOD_NAME_MAPPING.put("eggs_benedict", "班尼迪克蛋");
        FOOD_NAME_MAPPING.put("escargots", "法式蜗牛");
        FOOD_NAME_MAPPING.put("falafel", "法拉费");
        FOOD_NAME_MAPPING.put("filet_mignon", "菲力牛排");
        FOOD_NAME_MAPPING.put("fish_and_chips", "炸鱼薯条");
        FOOD_NAME_MAPPING.put("foie_gras", "鹅肝酱");
        FOOD_NAME_MAPPING.put("french_fries", "法式薯条");
        FOOD_NAME_MAPPING.put("french_onion_soup", "法式洋葱汤");
        FOOD_NAME_MAPPING.put("french_toast", "法式吐司");
        FOOD_NAME_MAPPING.put("fried_calamari", "炸鱿鱼圈");
        FOOD_NAME_MAPPING.put("fried_rice", "炒饭");
        FOOD_NAME_MAPPING.put("frozen_yogurt", "冻酸奶");
        FOOD_NAME_MAPPING.put("garlic_bread", "蒜蓉面包");
        FOOD_NAME_MAPPING.put("gnocchi", "土豆团子");
        FOOD_NAME_MAPPING.put("greek_salad", "希腊沙拉");
        FOOD_NAME_MAPPING.put("grilled_cheese_sandwich", "烤芝士三明治");
        FOOD_NAME_MAPPING.put("grilled_salmon", "烤三文鱼");
        FOOD_NAME_MAPPING.put("guacamole", "鳄梨酱");
        FOOD_NAME_MAPPING.put("gyoza", "煎饺");
        FOOD_NAME_MAPPING.put("hamburger", "汉堡包");
        FOOD_NAME_MAPPING.put("hot_and_sour_soup", "酸辣汤");
        FOOD_NAME_MAPPING.put("hot_dog", "热狗");
        FOOD_NAME_MAPPING.put("huevos_rancheros", "牧场式鸡蛋");
        FOOD_NAME_MAPPING.put("hummus", "鹰嘴豆泥");
        FOOD_NAME_MAPPING.put("ice_cream", "冰淇淋");
        FOOD_NAME_MAPPING.put("lasagna", "千层面");
        FOOD_NAME_MAPPING.put("lobster_bisque", "龙虾浓汤");
        FOOD_NAME_MAPPING.put("lobster_roll_sandwich", "龙虾卷");
        FOOD_NAME_MAPPING.put("macaroni_and_cheese", "芝士通心粉");
        FOOD_NAME_MAPPING.put("macarons", "马卡龙");
        FOOD_NAME_MAPPING.put("miso_soup", "味噌汤");
        FOOD_NAME_MAPPING.put("mussels", "贻贝");
        FOOD_NAME_MAPPING.put("nachos", "墨西哥玉米片");
        FOOD_NAME_MAPPING.put("omelette", "煎蛋卷");
        FOOD_NAME_MAPPING.put("onion_rings", "洋葱圈");
        FOOD_NAME_MAPPING.put("oysters", "牡蛎");
        FOOD_NAME_MAPPING.put("pad_thai", "泰式炒河粉");
        FOOD_NAME_MAPPING.put("paella", "海鲜饭");
        FOOD_NAME_MAPPING.put("pancakes", "煎饼");
        FOOD_NAME_MAPPING.put("panna_cotta", "意式奶冻");
        FOOD_NAME_MAPPING.put("peking_duck", "北京烤鸭");
        FOOD_NAME_MAPPING.put("pho", "越南河粉");
        FOOD_NAME_MAPPING.put("pizza", "披萨");
        FOOD_NAME_MAPPING.put("pork_chop", "猪排");
        FOOD_NAME_MAPPING.put("poutine", "肉汁薯条");
        FOOD_NAME_MAPPING.put("prime_rib", "上等肋排");
        FOOD_NAME_MAPPING.put("pulled_pork_sandwich", "手撕猪肉三明治");
        FOOD_NAME_MAPPING.put("ramen", "拉面");
        FOOD_NAME_MAPPING.put("ravioli", "意大利饺");
        FOOD_NAME_MAPPING.put("red_velvet_cake", "红丝绒蛋糕");
        FOOD_NAME_MAPPING.put("risotto", "烩饭");
        FOOD_NAME_MAPPING.put("samosa", "咖喱角");
        FOOD_NAME_MAPPING.put("sashimi", "生鱼片");
        FOOD_NAME_MAPPING.put("scallops", "扇贝");
        FOOD_NAME_MAPPING.put("seaweed_salad", "海藻沙拉");
        FOOD_NAME_MAPPING.put("shrimp_and_grits", "虾仁玉米粥");
        FOOD_NAME_MAPPING.put("spaghetti_bolognese", "意大利肉酱面");
        FOOD_NAME_MAPPING.put("spaghetti_carbonara", "卡邦尼意面");
        FOOD_NAME_MAPPING.put("spring_rolls", "春卷");
        FOOD_NAME_MAPPING.put("steak", "牛排");
        FOOD_NAME_MAPPING.put("strawberry_shortcake", "草莓松饼");
        FOOD_NAME_MAPPING.put("sushi", "寿司");
        FOOD_NAME_MAPPING.put("tacos", "墨西哥卷饼");
        FOOD_NAME_MAPPING.put("takoyaki", "章鱼小丸子");
        FOOD_NAME_MAPPING.put("tiramisu", "提拉米苏");
        FOOD_NAME_MAPPING.put("tuna_tartare", "金枪鱼塔塔");
        FOOD_NAME_MAPPING.put("waffles", "华夫饼");
    }

    @PostConstruct
    public void init() throws ModelNotFoundException, MalformedModelException, IOException {
        log.info("初始化图像识别预测器...");
        
        Translator<Image, Classifications> translator = ImageClassificationTranslator.builder()
                .addTransform(new Resize(inputWidth, inputHeight))
                .addTransform(new ToTensor())
                .optSynsetArtifactName("synset.txt")
                .optApplySoftmax(true)
                .build();
        
        predictor = foodModel.newPredictor(translator);
        log.info("图像识别预测器初始化完成");
    }

    public RecognitionResult recognize(InputStream imageStream) throws IOException, TranslateException {
        log.info("开始识别图像...");
        
        Image image = ImageFactory.getInstance().fromInputStream(imageStream);
        return performRecognition(image);
    }

    public RecognitionResult recognize(Path imagePath) throws IOException, TranslateException {
        log.info("开始识别图像: {}", imagePath);
        
        Image image = ImageFactory.getInstance().fromFile(imagePath);
        return performRecognition(image);
    }

    @Cacheable(value = "foodRecognition", key = "#imageHash", unless = "#result == null")
    private RecognitionResult performRecognition(Image image) throws TranslateException {
        log.debug("执行图像识别推理...");
        
        Classifications classifications = predictor.predict(image);
        
        Optional<Classifications.Classification> bestMatch = classifications.getTopK(1).stream()
                .filter(c -> c.getProbability() >= threshold)
                .findFirst();
        
        if (bestMatch.isPresent()) {
            Classifications.Classification classification = bestMatch.get();
            String foodName = classification.getClassName();
            double confidence = classification.getProbability();
            
            String foodNameCn = FOOD_NAME_MAPPING.getOrDefault(foodName, foodName);
            
            log.info("识别成功: {} ({}), 置信度: {}", foodName, foodNameCn, confidence);
            
            return new RecognitionResult(foodName, foodNameCn, confidence, true);
        }
        
        log.warn("未能识别出食物，置信度低于阈值: {}", threshold);
        return new RecognitionResult(null, null, 0.0, false);
    }

    @Async("imageRecognitionExecutor")
    public CompletableFuture<RecognitionResult> recognizeAsync(InputStream imageStream) {
        try {
            return CompletableFuture.completedFuture(recognize(imageStream));
        } catch (IOException | TranslateException e) {
            log.error("异步识别图像失败", e);
            return CompletableFuture.completedFuture(new RecognitionResult(null, null, 0.0, false));
        }
    }

    @Async("imageRecognitionExecutor")
    public CompletableFuture<RecognitionResult> recognizeAsync(Path imagePath) {
        try {
            return CompletableFuture.completedFuture(recognize(imagePath));
        } catch (IOException | TranslateException e) {
            log.error("异步识别图像失败", e);
            return CompletableFuture.completedFuture(new RecognitionResult(null, null, 0.0, false));
        }
    }

    public String getChineseName(String englishName) {
        return FOOD_NAME_MAPPING.getOrDefault(englishName, englishName);
    }

    public List<Classifications.Classification> recognizeTopK(InputStream imageStream, int k) throws IOException, TranslateException {
        Image image = ImageFactory.getInstance().fromInputStream(imageStream);
        Classifications classifications = predictor.predict(image);
        return classifications.getTopK(k);
    }

    public static class RecognitionResult {
        private final String foodName;
        private final String foodNameCn;
        private final double confidence;
        private final boolean success;

        public RecognitionResult(String foodName, String foodNameCn, double confidence, boolean success) {
            this.foodName = foodName;
            this.foodNameCn = foodNameCn;
            this.confidence = confidence;
            this.success = success;
        }

        public String getFoodName() {
            return foodName;
        }

        public String getFoodNameCn() {
            return foodNameCn;
        }

        public double getConfidence() {
            return confidence;
        }

        public boolean isSuccess() {
            return success;
        }
    }
}
