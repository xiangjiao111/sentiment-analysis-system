package com.example.sentiment.model;

import lombok.Data;

@Data
public class AnalysisResponse {
    private EmotionType emotion;
    private Double confidence;
    private String suggestion;
    private String reply;
    private String sessionId;
}
