package com.zhihuishiguang.config;

import ai.djl.MalformedModelException;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelNotFoundException;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;

@Slf4j
@Configuration
public class DJLConfig {

    @Value("${djl.model.food101.name:food101_resnet50}")
    private String modelName;

    @Value("${djl.model.food101.artifact-id:resnet50}")
    private String artifactId;

    @Value("${djl.model.food101.input-height:224}")
    private int inputHeight;

    @Value("${djl.model.food101.input-width:224}")
    private int inputWidth;

    @Value("${djl.model.food101.input-channels:3}")
    private int inputChannels;

    @Value("${djl.model.food101.threshold:0.5}")
    private double threshold;

    private ZooModel<?, ?> foodModel;

    @Bean
    public ZooModel<?, ?> foodModel() throws ModelNotFoundException, MalformedModelException, IOException {
        log.info("正在加载 Food-101 模型...");
        
        Criteria.Builder<ai.djl.modality.Classifications, ai.djl.modality.Classifications> builder =
                Criteria.builder()
                        .optApplication(ai.djl.Application.CV.IMAGE_CLASSIFICATION)
                        .setTypes(ai.djl.modality.Classifications.class, ai.djl.modality.Classifications.class)
                        .optArtifactId("pytorch/" + artifactId)
                        .optProgress(new ProgressBar())
                        .optEngine("PyTorch");
        
        Criteria<ai.djl.modality.Classifications, ai.djl.modality.Classifications> criteria = builder.build();
        
        foodModel = criteria.loadModel();
        log.info("Food-101 模型加载成功！");
        
        return foodModel;
    }

    @Bean
    public int getInputHeight() {
        return inputHeight;
    }

    @Bean
    public int getInputWidth() {
        return inputWidth;
    }

    @Bean
    public int getInputChannels() {
        return inputChannels;
    }

    @Bean
    public double getThreshold() {
        return threshold;
    }

    @PreDestroy
    public void closeModel() {
        if (foodModel != null) {
            log.info("正在关闭 Food-101 模型...");
            foodModel.close();
            log.info("Food-101 模型已关闭");
        }
    }
}
