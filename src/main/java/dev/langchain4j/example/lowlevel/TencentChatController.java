package dev.langchain4j.example.lowlevel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.*;
import okhttp3.RequestBody;
import okhttp3.sse.EventSource;
import okhttp3.sse.EventSourceListener;
import okhttp3.sse.EventSources;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;


/**
 * 腾讯云混元大模型控制器
 * 提供流式聊天接口，支持SSE响应
 */
@Slf4j
@RestController
@RequestMapping("/tencent")
public class TencentChatController {

    @Value("${tencent.cloud.api-key:}")
    private String tencentApiKey;

    @Value("${tencent.cloud.base-url:https://hunyuan.tencentcloudapi.com/v1}")
    private String tencentBaseUrl;

    @Value("${tencent.cloud.model-name:hunyuan-pro}")
    private String tencentModelName;

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 腾讯云流式聊天接口（使用OkHttp SSE）
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> stream(@RequestParam(value = "message", defaultValue = "Hello") String message) {
        log.info("腾讯云流式聊天请求: message={}", message);

        return
                Flux.push(sink -> {

                    String requestBody;
                    try {
                        requestBody = buildRequestBody(message);
                    } catch (Exception e) {
                        log.error("构建请求体失败", e);
                        sink.error(e);
                        return;
                    }

                    Request request = new Request.Builder()
                            .url(tencentBaseUrl + "/chat/completions")
                            .addHeader("Authorization", "Bearer " + tencentApiKey)
                            .addHeader("Content-Type", "application/json")
                            .post(RequestBody.create(
                                    requestBody,
                                    okhttp3.MediaType.parse("application/json")))
                            .build();

                    EventSource.Factory factory = EventSources.createFactory(client);

                    EventSource eventSource = factory.newEventSource(request, new EventSourceListener() {

                        @Override
                        public void onOpen(EventSource eventSource, Response response) {
                            log.info("SSE连接已打开");
                        }

                        @Override
                        public void onEvent(EventSource eventSource,
                                            String id,
                                            String type,
                                            String data) {

                            try {
                                JsonNode json = objectMapper.readTree(data);
                                JsonNode choice = json.path("choices").path(0);

                                if (choice.isMissingNode()) {
                                    return;
                                }

                                // 1️⃣ 处理增量内容
                                JsonNode contentNode = choice.path("delta").path("content");
                                if (!contentNode.isMissingNode() && !contentNode.isNull()) {
                                    String content = contentNode.asText();
                                    if (!content.isEmpty()) {
                                        sink.next(ServerSentEvent.builder(content).build());
                                    }
                                }

                                // 2️⃣ 处理结束标志
                                JsonNode finishReason = choice.path("finish_reason");
                                if (!finishReason.isMissingNode() && !finishReason.isNull()) {
                                    sink.complete();
                                    eventSource.cancel();
                                }

                            } catch (Exception e) {
                                log.error("处理SSE事件失败", e);
                                sink.error(e);
                                eventSource.cancel();
                            }
                        }

                        @Override
                        public void onFailure(EventSource eventSource,
                                              Throwable t,
                                              Response response) {
                            log.error("SSE连接失败: {}", t.getMessage(), t);
                            sink.error(t);
                        }

                        @Override
                        public void onClosed(EventSource eventSource) {
                            log.info("SSE连接已关闭");
                            sink.complete();
                        }
                    });

                    // ✅ 关键：绑定 Flux 生命周期
                    sink.onCancel(() -> {
                        eventSource.cancel();
                    });

                    sink.onDispose(() -> {
                        eventSource.cancel();
                    });
                });

    }

    /**
     * 构建请求体
     */
    private String buildRequestBody(String message) throws Exception {
        return objectMapper.writeValueAsString(new ChatRequest(tencentModelName, message, true));
    }

    /**
     * 聊天请求体
     */
    private static class ChatRequest {
        public String model;
        public Message[] messages;
        public boolean stream;

        public ChatRequest(String model, String message, boolean stream) {
            this.model = model;
            this.messages = new Message[]{new Message("user", message)};
            this.stream = stream;
        }
    }

    private static class Message {
        public String role;
        public String content;

        public Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
