package com.example.sentiment.controller;

import com.example.sentiment.model.*;
import com.example.sentiment.repository.ConversationRepository;
import com.example.sentiment.service.ReplyGenerationService;
import com.example.sentiment.service.SentimentAnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/api/sentiment")
@CrossOrigin(origins = "*")
public class SentimentController {

    @Autowired
    private SentimentAnalysisService analysisService;

    @Autowired
    private ReplyGenerationService replyService;

    @Autowired
    private ConversationRepository conversationRepository;  // 添加这个

    @PostMapping("/analyze")
    public AnalysisResponse analyzeMessage(@Valid @RequestBody AnalysisRequest request) {
        log.info("分析消息: {}", request.getMessage());

        // 情感分析
        SentimentResult sentimentResult = analysisService.analyzeSentiment(request.getMessage());

        // 生成回复
        String reply = replyService.generateReply(sentimentResult, request.getMessage());

        // 保存对话记录到 conversation 表
        Conversation conversation = new Conversation();
        conversation.setSessionId(request.getSessionId());
        conversation.setUserMessage(request.getMessage());
        conversation.setAiResponse(reply);
        conversation.setEmotionType(sentimentResult.getEmotion().toString());
        conversation.setTimestamp(LocalDateTime.now());

        conversationRepository.save(conversation);  // 保存到数据库

        // 构建响应
        AnalysisResponse response = new AnalysisResponse();
        response.setEmotion(sentimentResult.getEmotion());
        response.setConfidence(sentimentResult.getConfidence());
        response.setSuggestion(sentimentResult.getSuggestion());
        response.setReply(reply);
        response.setSessionId(request.getSessionId());

        return response;
    }
}