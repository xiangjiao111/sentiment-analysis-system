package com.example.sentiment.service;

import com.example.sentiment.model.EmotionType;
import com.example.sentiment.model.SentimentResult;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ReplyGenerationService {

    private final Map<EmotionType, List<String>> replyTemplates;

    public ReplyGenerationService() {
        replyTemplates = new HashMap<>();
        initReplyTemplates();
    }

    private void initReplyTemplates() {
        // 开心回复模板
        replyTemplates.put(EmotionType.HAPPY, Arrays.asList(
                "真为你感到开心！继续保持这份好心情！",
                "看到你开心我也很开心，能分享一下是什么好事吗？",
                "你的快乐感染了我，希望每天都这么开心！"
        ));

        // 悲伤回复模板
        replyTemplates.put(EmotionType.SAD, Arrays.asList(
                "我在这里陪着你，想说什么都可以。",
                "难过是正常的，但请记住你并不孤单。",
                "给你一个温暖的拥抱，一切都会好起来的。"
        ));

        // 愤怒回复模板
        replyTemplates.put(EmotionType.ANGRY, Arrays.asList(
                "我理解你的愤怒，让我们先冷静一下好吗？",
                "深呼吸，我们可以一起想办法解决这个问题。",
                "生气解决不了问题，不如我们心平气和地聊聊？"
        ));

        // 其他情感模板...
    }

    public String generateReply(SentimentResult sentimentResult, String context) {
        EmotionType emotion = sentimentResult.getEmotion();
        List<String> templates = replyTemplates.getOrDefault(emotion,
                Collections.singletonList("嗯，我明白了。我们可以继续聊这个话题。"));

        // 根据置信度和上下文选择最合适的回复
        String selectedTemplate = templates.get(new Random().nextInt(templates.size()));

        // 个性化回复
        return personalizeReply(selectedTemplate, sentimentResult, context);
    }

    private String personalizeReply(String template, SentimentResult sentiment, String context) {
        // 根据情感强度调整回复
        if (sentiment.getConfidence() > 0.8) {
            return "我能很清楚地感受到你的情绪。" + template;
        } else if (sentiment.getConfidence() < 0.4) {
            return "我可能不太确定你的感受，" + template;
        }
        return template;
    }
}