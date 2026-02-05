package dev.langchain4j.example.lowlevel;

import dev.langchain4j.example.aiservice.MemoryChatService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 带记忆功能的聊天控制器
 * 提供RESTful API用于会话管理、聊天和RAG检索
 */
@Slf4j
@RestController
@RequestMapping("/memory-chat")
public class MemoryChatController {

    @Autowired
    private MemoryChatService memoryChatService;

    // ==================== 会话管理 ====================

    /**
     * 创建新会话
     */
    @PostMapping("/session")
    public Map<String, String> createSession(
            @RequestParam(value = "background", required = false) String background) {
        log.info("创建新会话请求: background={}", background);
        String sessionId = memoryChatService.createSession(background);
        return Map.of(
            "sessionId", sessionId,
            "message", "Session created successfully",
            "background", background != null ? background : "Default: You are a helpful assistant"
        );
    }

    /**
     * 更新背景
     */
    @PutMapping("/session/{sessionId}/background")
    public Map<String, String> updateBackground(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> request) {
        String newBackground = request.get("background");
        log.info("更新会话背景请求: sessionId={}", sessionId);
        memoryChatService.updateBackground(sessionId, newBackground);
        return Map.of(
            "sessionId", sessionId,
            "message", "Background updated successfully",
            "background", newBackground
        );
    }

    // ==================== 普通聊天 ====================

    /**
     * 普通聊天（不带RAG）
     */
    @PostMapping(value = "/session/{sessionId}/chat/stream",
                produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chatStream(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> request) {
        String userMessage = request.get("message");
        log.info("流式聊天请求: sessionId={}, userMessage={}", sessionId, userMessage);
        return memoryChatService.chatStream(sessionId, userMessage);
    }

    // ==================== RAG 功能 ====================

    /**
     * 上传文档（RAG）
     */
    @PostMapping(value = "/rag/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> uploadDocument(@RequestParam("file") MultipartFile file) {
        log.info("收到文档上传请求: {}", file.getOriginalFilename());
        boolean success = memoryChatService.uploadDocument(file);

        Map<String, Object> result = new HashMap<>();
        result.put("success", success);
        result.put("fileName", file.getOriginalFilename());
        result.put("message", success ? "文档上传并索引成功" : "文档处理失败");

        return ResponseEntity.ok(result);
    }


    /**
     * RAG流式问答（带会话支持）
     */
    @PostMapping(value = "/rag/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> ragAskStream(@RequestBody RagAskRequest request) {
        log.info("收到RAG流式问答请求: question={}, sessionId={}", request.getQuestion(), request.getSessionId());
        return memoryChatService.ragChatStream(request.getQuestion(), request.getSessionId())
                .doOnComplete(() -> log.info("RAG流式问答完成"));
    }

    /**
     * 清空向量存储
     */
    @PostMapping("/rag/clear")
    public ResponseEntity<Map<String, String>> clearVectorStore() {
        memoryChatService.clearVectorStore();
        Map<String, String> response = new HashMap<>();
        response.put("message", "向量存储已清空");
        return ResponseEntity.ok(response);
    }

    // ==================== 请求DTO ====================

    /**
     * RAG问答请求
     */
    @Data
    public static class RagAskRequest {
        private String question;
        private String sessionId;  // 会话ID，用于关联历史对话
    }
}
