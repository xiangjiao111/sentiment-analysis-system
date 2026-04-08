package com.example.sentiment.repository;

import com.example.sentiment.model.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    // 根据会话ID查询对话历史
    List<Conversation> findBySessionIdOrderByTimestampAsc(String sessionId);

    // 根据情感类型查询
    List<Conversation> findByEmotionType(String emotionType);
}