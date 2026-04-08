package com.example.sentiment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableCaching
@EnableScheduling
public class SentimentAnalysisApplication {
    public static void main(String[] args) {
        SpringApplication.run(SentimentAnalysisApplication.class, args);
        System.out.println("情感分析系统启动成功！");
    }
}