// API请求响应模型
package com.example.sentiment.model;

import lombok.Data;
import javax.validation.constraints.NotBlank;

@Data
public class AnalysisRequest {
    @NotBlank(message = "消息内容不能为空")
    private String message;

    private String sessionId; // 会话ID，用于跟踪对话上下文
}

