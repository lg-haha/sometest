package com.lg.langchain4jstudy.ai.chat;

import java.util.List;

/**
 * @PackageName: com.lg.langchain4jstudy.ai.chat
 * @ClassName: ChatRequest
 * @Description: 聊天接口请求体，对应前端 POST /api/chat/stream 的 JSON body
 * @author: lg
 */
public record ChatRequest(String message, List<ChatMessage> history) {

    /**
     * 单条对话消息，role 取值 user / assistant
     */
    public record ChatMessage(String role, String content) {
    }
}
