package com.example.sentiment.service;

import com.example.sentiment.model.EmotionType;
import com.example.sentiment.model.SentimentResult;
import com.example.sentiment.repository.SentimentResultRepository;
import com.hankcs.hanlp.HanLP;
import com.hankcs.hanlp.seg.common.Term;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class SentimentAnalysisService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private SentimentResultRepository resultRepository;

    // 情感词典
    private static final Map<String, EmotionType> POSITIVE_WORDS = new HashMap<>();
    private static final Map<String, EmotionType> NEGATIVE_WORDS = new HashMap<>();
    private static final Map<String, EmotionType> EMOTION_WORDS = new HashMap<>();

    // 程度副词权重
    private static final Map<String, Double> INTENSIFIER = new HashMap<>();

    @javax.annotation.PostConstruct
    public void init() {
        // 初始化情感词典
        initEmotionDictionary();
        // 初始化程度副词
        initIntensifier();
    }

    private void initEmotionDictionary() {
        // 积极词汇
        POSITIVE_WORDS.put("开心", EmotionType.HAPPY);
        POSITIVE_WORDS.put("高兴", EmotionType.HAPPY);
        POSITIVE_WORDS.put("快乐", EmotionType.HAPPY);
        POSITIVE_WORDS.put("兴奋", EmotionType.HAPPY);
        POSITIVE_WORDS.put("幸福", EmotionType.HAPPY);

        // 消极词汇
        NEGATIVE_WORDS.put("伤心", EmotionType.SAD);
        NEGATIVE_WORDS.put("难过", EmotionType.SAD);
        NEGATIVE_WORDS.put("痛苦", EmotionType.SAD);
        NEGATIVE_WORDS.put("绝望", EmotionType.DEPRESSED);
        NEGATIVE_WORDS.put("抑郁", EmotionType.DEPRESSED);

        // 愤怒词汇
        NEGATIVE_WORDS.put("生气", EmotionType.ANGRY);
        NEGATIVE_WORDS.put("愤怒", EmotionType.ANGRY);
        NEGATIVE_WORDS.put("恼火", EmotionType.ANGRY);

        // 恐惧词汇
        NEGATIVE_WORDS.put("害怕", EmotionType.FEAR);
        NEGATIVE_WORDS.put("恐惧", EmotionType.FEAR);
        NEGATIVE_WORDS.put("担心", EmotionType.ANXIOUS);
        NEGATIVE_WORDS.put("焦虑", EmotionType.ANXIOUS);

        // 爱意词汇
        POSITIVE_WORDS.put("爱", EmotionType.LOVE);
        POSITIVE_WORDS.put("喜欢", EmotionType.LOVE);
        POSITIVE_WORDS.put("想念", EmotionType.LOVE);
    }

    private void initIntensifier() {
        INTENSIFIER.put("非常", 1.5);
        INTENSIFIER.put("特别", 1.5);
        INTENSIFIER.put("超级", 1.8);
        INTENSIFIER.put("有点", 0.7);
        INTENSIFIER.put("稍微", 0.6);
        INTENSIFIER.put("极其", 2.0);
        INTENSIFIER.put("十分", 1.5);
    }

    /**
     * 分析文本情感
     */
    public SentimentResult analyzeSentiment(String text) {
        // 先从缓存获取（使用 try-catch 处理异常）
        String cacheKey = "sentiment:" + text.hashCode();
        SentimentResult cached = null;
        try {
            Object cachedObj = redisTemplate.opsForValue().get(cacheKey);
            if (cachedObj instanceof SentimentResult) {
                cached = (SentimentResult) cachedObj;
            }
            if (cached != null) {
                log.info("从缓存获取情感分析结果");
                return cached;
            }
        } catch (Exception e) {
            log.warn("读取缓存失败，继续执行分析: {}", e.getMessage());
        }

        // 执行情感分析
        SentimentResult result = performAnalysis(text);

        // 存入缓存（使用 try-catch 处理异常）
        try {
            redisTemplate.opsForValue().set(cacheKey, result, 1, TimeUnit.HOURS);
        } catch (Exception e) {
            log.warn("保存缓存失败: {}", e.getMessage());
        }

        return result;
    }

    /**
     * 执行情感分析
     */
    private SentimentResult performAnalysis(String text) {
        // 分词
        List<Term> terms = HanLP.segment(text);

        // 情感得分
        double positiveScore = 0;
        double negativeScore = 0;
        EmotionType detectedEmotion = EmotionType.NEUTRAL;
        Map<EmotionType, Double> emotionScores = new HashMap<>();

        // 分析每个词汇
        double intensifier = 1.0;

        for (int i = 0; i < terms.size(); i++) {
            Term term = terms.get(i);
            String word = term.word;

            // 检查程度副词
            if (INTENSIFIER.containsKey(word)) {
                intensifier = INTENSIFIER.get(word);
                continue;
            }

            // 情感词匹配
            if (POSITIVE_WORDS.containsKey(word)) {
                EmotionType emotion = POSITIVE_WORDS.get(word);
                double score = 1.0 * intensifier;
                positiveScore += score;
                emotionScores.merge(emotion, score, Double::sum);
                intensifier = 1.0;
            } else if (NEGATIVE_WORDS.containsKey(word)) {
                EmotionType emotion = NEGATIVE_WORDS.get(word);
                double score = -1.0 * intensifier;
                negativeScore += Math.abs(score);
                emotionScores.merge(emotion, Math.abs(score), Double::sum);
                intensifier = 1.0;
            }

            // 检查否定词
            if (word.equals("不") || word.equals("没") || word.equals("不是")) {
                if (i + 1 < terms.size()) {
                    // 否定后面的情感词
                    intensifier = -0.5;
                }
            }
        }

        // 综合判断情感
        double totalScore = positiveScore + negativeScore;
        double confidence = Math.min(Math.abs(totalScore) / 5.0, 1.0);

        if (totalScore > 1.0) {
            // 找出得分最高的积极情感
            detectedEmotion = emotionScores.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(EmotionType.HAPPY);
        } else if (totalScore < -0.5) {
            // 找出得分最高的消极情感
            detectedEmotion = emotionScores.entrySet().stream()
                    .filter(e -> e.getValue() > 0)
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(EmotionType.SAD);
        } else {
            detectedEmotion = EmotionType.NEUTRAL;
            confidence = 0.6;
        }

        // 生成回复建议
        String suggestion = generateSuggestion(detectedEmotion, text);

        // 保存结果
        SentimentResult result = new SentimentResult();
        result.setOriginalText(text);
        result.setEmotion(detectedEmotion);
        result.setConfidence(confidence);
        result.setSuggestion(suggestion);
        result.setCreateTime(LocalDateTime.now());

        // 保存到数据库
        try {
            resultRepository.save(result);
        } catch (Exception e) {
            log.error("保存到数据库失败: {}", e.getMessage());
        }

        return result;
    }

    /**
     * 生成回复建议
     */
    private String generateSuggestion(EmotionType emotion, String originalText) {
        switch (emotion) {
            case HAPPY:
                return "对方心情很好！可以这样回复：\"" +
                        getHappyReply(originalText) + "\" 多分享快乐的经历，保持积极的交流氛围。";
            case SAD:
                return "对方看起来有些难过。建议回复：\"" +
                        getSadReply(originalText) + "\" 给予关心和安慰，表达你的支持。";
            case ANGRY:
                return "对方情绪比较激动。建议先冷静下来，回复：\"" +
                        getAngryReply(originalText) + "\" 避免争论，先倾听和理解。";
            case FEAR:
                return "对方感到害怕。给予安全感很重要，回复：\"" +
                        getFearReply(originalText) + "\" 提供支持和保护。";
            case DEPRESSED:
                return "对方可能有抑郁情绪。需要特别关注：\"" +
                        getDepressedReply(originalText) + "\" 建议寻求专业帮助，持续关心。";
            case ANXIOUS:
                return "对方感到焦虑。帮助缓解压力：\"" +
                        getAnxiousReply(originalText) + "\" 提供实际帮助和建议。";
            case LOVE:
                return "对方表达了爱意。温暖回应：\"" +
                        getLoveReply(originalText) + "\" 珍惜这份感情。";
            default:
                return "保持正常交流，可以分享有趣的话题或日常。";
        }
    }

    private String getHappyReply(String text) {
        if (text.contains("开心") || text.contains("高兴")) {
            return "看到你这么开心，我也跟着高兴起来了！是什么事情让你这么快乐呀？";
        }
        return "听到你心情这么好真棒！继续保持这份好心情哦～";
    }

    private String getSadReply(String text) {
        return "我感受到你现在可能有些难过。如果愿意的话，可以和我聊聊，我会一直在这里陪着你。";
    }

    private String getAngryReply(String text) {
        return "我理解你现在很生气，先深呼吸一下。可以告诉我发生了什么吗？我们一起想办法解决。";
    }

    private String getFearReply(String text) {
        return "别害怕，我会一直在这里支持你。你不是一个人在面对，我们可以一起想办法。";
    }

    private String getDepressedReply(String text) {
        return "我能感受到你的情绪很低落。请记住，你的感受很重要。要不要和专业的心理咨询师聊聊？他们会给你很好的帮助。我也一直在。";
    }

    private String getAnxiousReply(String text) {
        return "我理解你的焦虑。让我们先放松一下，深呼吸。可以具体说说是什么让你感到焦虑吗？我们一起分析。";
    }

    private String getLoveReply(String text) {
        return "听到你这么说，我心里暖暖的。能和你交流真的很开心，谢谢你。";
    }

    /**
     * 分析对话上下文情感变化
     */
    public Map<String, Object> analyzeConversationContext(List<String> messages) {
        Map<String, Object> contextAnalysis = new HashMap<>();
        List<SentimentResult> results = new ArrayList<>();

        for (String message : messages) {
            SentimentResult result = analyzeSentiment(message);
            results.add(result);
        }

        // 计算情感趋势
        double avgConfidence = results.stream()
                .mapToDouble(SentimentResult::getConfidence)
                .average()
                .orElse(0.0);

        Map<EmotionType, Long> emotionCount = new HashMap<>();
        for (SentimentResult result : results) {
            emotionCount.merge(result.getEmotion(), 1L, Long::sum);
        }

        EmotionType dominantEmotion = emotionCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(EmotionType.NEUTRAL);

        contextAnalysis.put("sentimentHistory", results);
        contextAnalysis.put("dominantEmotion", dominantEmotion);
        contextAnalysis.put("averageConfidence", avgConfidence);
        contextAnalysis.put("emotionDistribution", emotionCount);

        return contextAnalysis;
    }
}