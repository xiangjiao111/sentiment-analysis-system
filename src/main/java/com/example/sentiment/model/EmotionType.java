package com.example.sentiment.model;

public enum EmotionType {
    HAPPY("开心", "对方心情很好，可以分享快乐的话题"),
    SAD("悲伤", "对方需要安慰和关心"),
    ANGRY("愤怒", "需要冷静处理，避免激化矛盾"),
    FEAR("恐惧", "给予安全感和支持"),
    NEUTRAL("平静", "正常交流即可"),
    LOVE("爱意", "表达温暖和爱意"),
    DEPRESSED("抑郁", "需要专业帮助和持续关注"),
    ANXIOUS("焦虑", "帮助缓解压力，给予支持");

    private String chineseName;
    private String defaultSuggestion;

    EmotionType(String chineseName, String defaultSuggestion) {
        this.chineseName = chineseName;
        this.defaultSuggestion = defaultSuggestion;
    }

    // getters...
}