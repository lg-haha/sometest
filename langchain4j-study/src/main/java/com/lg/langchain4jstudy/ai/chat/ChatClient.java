package com.lg.langchain4jstudy.ai.chat;

import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;

/**
 * @PackageName: com.lg.langchain4jstudy.ai.chat
 * @ClassName: ChatClient
 * @Description: 聊天接口，以 SSE 流式方式逐段返回模型输出，前端按 data: 行解析实现打字机效果
 * @author: lg
 * @data: 2026/11/10 15:41
 */
@RestController
@RequestMapping("/api/chat")
public class ChatClient {

    private static final Logger log = LoggerFactory.getLogger(ChatClient.class);

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@RequestBody ChatRequest request) {
        String message = request.message();
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("message cannot be null or blank");
        }

        OpenAiStreamingChatModel model = OpenAiStreamingChatModel.builder()
                .apiKey(System.getenv("KIMI_API_KEY"))
                .baseUrl("https://api.kimi.com/coding/v1")
                .modelName("k3.1-pro")
                .build();

        // 超时设为 0 表示不主动超时，由流式回调自行 complete
        SseEmitter emitter = new SseEmitter(0L);

        model.chat(message, new StreamingChatResponseHandler() {
            @Override
            public void onPartialResponse(String partialResponse) {
                try {
                    // 每个片段作为一个 SSE data 事件推送
                    emitter.send(SseEmitter.event().data(partialResponse));
                } catch (IOException e) {
                    emitter.completeWithError(e);
                }
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                emitter.complete();
            }

            @Override
            public void onError(Throwable error) {
                log.error("流式聊天出错", error);
                emitter.completeWithError(error);
            }
        });
        return emitter;
    }
}
