package dev.langchain4j.example.aiservice;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.example.rag.VectorStoreAdapter;
import dev.langchain4j.example.rag.parser.DocumentParseException;
import dev.langchain4j.example.rag.parser.DocumentParserChain;
import dev.langchain4j.example.utils.Utils;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import reactor.core.publisher.Flux;
import reactor.core.publisher.FluxSink;
import reactor.core.publisher.Sinks;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * 带记忆功能的聊天服务
 * 支持聊天背景设定和会话管理
 */
@Slf4j
@Service
public class MemoryChatService {

    @Autowired
    @Qualifier("chatModel")
    private ChatModel chatModel;

    @Autowired
    @Qualifier("streamingChatModel")
    private StreamingChatModel streamingChatModel;

    // RAG 相关依赖
    @Autowired(required = false)
    private VectorStoreAdapter vectorStoreAdapter;

    @Autowired(required = false)
    private DocumentParserChain parserChain;

    @Autowired(required = false)
    private EmbeddingModel embeddingModel;

    @Value("${rag.upload.dir}")
    private String uploadDir;

    @Value("${rag.max.segment.length}")
    private int maxSegmentLength;

    @Value("${rag.max.overlap.length}")
    private int maxOverlapLength;

    @Value("${rag.max.results}")
    private int maxResults;

    @Value("${rag.min.score}")
    private double minScore;

    private Path uploadPath;

    // 会话存储：sessionId -> ChatMemory
    private final Map<String, ChatMemory> sessionMemories = new ConcurrentHashMap<>();

    // 会话背景：sessionId -> systemPrompt
    private final Map<String, String> sessionBackgrounds = new ConcurrentHashMap<>();

    // 会话计数器
    private final AtomicInteger sessionCounter = new AtomicInteger(0);

    //默认会话背景
    private final String BACK_GROUND = """
                你是一个智能问答助手。请根据提供的上下文信息回答用户的问题。

                要求：
                1. 优先基于提供的上下文信息回答问题
                2. 如果上下文中没有相关信息，请明确告知用户
                3. 回答要准确、简洁、易于理解
                4. 如果可以，在回答中引用来源文档

                参考内容：
                """;

    @PostConstruct
    public void init() {
        // 初始化上传目录
        String defaultUploadDir = uploadDir != null ? uploadDir : "./uploads";
        this.uploadPath = Paths.get(defaultUploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadPath);
            log.info("RAG上传目录初始化完成: {}", this.uploadPath);
        } catch (IOException e) {
            log.error("无法创建上传目录: {}", this.uploadPath, e);
        }
    }

    /**
     * 创建新会话
     */
    public String createSession(String background) {
        String sessionId = "session-" + sessionCounter.incrementAndGet();

        // 创建聊天记忆（保留最近20条消息）
        ChatMemory memory = MessageWindowChatMemory.builder()
                .maxMessages(20)
                .build();

        sessionMemories.put(sessionId, memory);

        // 设置会话背景
        if (background != null && !background.isEmpty()) {
            sessionBackgrounds.put(sessionId, background);
            memory.add(new dev.langchain4j.data.message.SystemMessage(background));
            log.info("创建新会话: {}, 背景设定: {}", sessionId, background);
        } else {
            log.info("创建新会话: {}, 无背景设定", sessionId);
        }

        return sessionId;
    }

    /**
     * 更新会话背景
     */
    public void updateBackground(String sessionId, String newBackground) {
        /*ChatMemory memory = sessionMemories.get(sessionId);
        if (memory == null) {
            log.warn("更新背景失败: 会话不存在 - {}", sessionId);
            throw new IllegalArgumentException("Session not found: " + sessionId);
        }*/

        // 移除所有旧的systemmessage
        /*List<ChatMessage> messages = memory.messages();
        messages.removeIf(msg -> msg instanceof dev.langchain4j.data.message.SystemMessage);
        //只保留一个新背景
        messages.add(0, new dev.langchain4j.data.message.SystemMessage(newBackground));*/

        sessionBackgrounds.put(sessionId, newBackground);

        log.info("更新会话背景: {}, 新背景: {}", sessionId, newBackground);
    }

    /**
     * 流式聊天（带记忆）
     */
    public Flux<ServerSentEvent<String>> chatStream(String sessionId, String userMessage) {
        log.info("收到流式聊天请求: sessionId={}, userMessage={}", sessionId, userMessage);

        ChatMemory memory = sessionMemories.get(sessionId);
        if (memory == null) {
            return Flux.error(new IllegalArgumentException("Session not found: " + sessionId));
        }

        List<ChatMessage> messages = new ArrayList<>();
        // 1️⃣ system message 永远最前
        String background = sessionBackgrounds.get(sessionId);
        if (background == null) {
            background = BACK_GROUND;
            sessionBackgrounds.put(sessionId,background);
        }
        messages.add(SystemMessage.from(background));

        // 1️⃣ 线程安全的 sink
        Sinks.Many<String> sink = Sinks.many()
                .replay().latest();

        // 2️⃣ 添加用户消息
        memory.add(new UserMessage(userMessage));
        log.info("给大模型发送消息：");
        Utils.printMemory(sessionId,memory);

        // 2️⃣ 再拼接 memory
        //这里memory.messages() 得到的只是一个副本，所以不能直接修改
        messages.addAll(memory.messages());

        streamingChatModel.chat(
                messages,
                new dev.langchain4j.model.chat.response.StreamingChatResponseHandler() {

                    @Override
                    public void onPartialResponse(String partialResponse) {
                        //log.info("大模型返回数据消息：sessionid={}, 消息={}",sessionId,partialResponse);
                        //sink.emitNext(partialResponse, Sinks.EmitFailureHandler.FAIL_FAST);
                    }

                    @Override
                    public void onCompleteResponse(ChatResponse completeResponse) {
                        memory.add(new AiMessage(completeResponse.aiMessage().text()));
                        log.info("大模型返回完成消息: sessionId={}, msg={}", sessionId, completeResponse);
                        log.info("当前存储的所有消息：");
                        Utils.printMemory(sessionId,memory);
                        sink.emitNext(completeResponse.aiMessage().text(), Sinks.EmitFailureHandler.FAIL_FAST);
                        sink.emitComplete(Sinks.EmitFailureHandler.FAIL_FAST);
                    }

                    @Override
                    public void onError(Throwable error) {
                        log.error("LLM error", error);
                        sink.emitError(error, Sinks.EmitFailureHandler.FAIL_FAST);
                    }
                }
        );

        // 3️⃣ 转为 SSE Flux（只在这里做一次转换）
        return sink.asFlux()
                .map(data -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(data)
                        .build());
    }

    // ==================== RAG 功能 ====================

    /**
     * 上传并处理文档（RAG）
     */
    public boolean uploadDocument(MultipartFile file) {
        if (parserChain == null || embeddingModel == null || vectorStoreAdapter == null) {
            log.warn("RAG依赖未注入，无法上传文档");
            return false;
        }

        try {
            String fileName = file.getOriginalFilename();
            log.info("开始处理上传文档: {}", fileName);

            if (!parserChain.supports(fileName)) {
                log.warn("不支持的文件类型: {}", fileName);
                return false;
            }

            Path targetPath = this.uploadPath.resolve(fileName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            File tempFile = targetPath.toFile();
            Document document = parserChain.parse(tempFile);

            DocumentSplitter splitter = DocumentSplitters.recursive(maxSegmentLength, maxOverlapLength);
            vectorStoreAdapter.addDocument(document, splitter, embeddingModel);

            log.info("文档处理完成: {}", fileName);
            return true;

        } catch (IOException e) {
            log.error("文件上传失败", e);
            return false;
        } catch (DocumentParseException e) {
            log.error("文档解析失败", e);
            return false;
        }
    }

    /**
     * 基于RAG的流式问答（带会话记忆）
     *
     * @param question 用户问题
     * @param sessionId 会话ID，用于关联历史对话
     * @return 流式响应
     */
    public Flux<ServerSentEvent<String>> ragChatStream(String question, String sessionId) {
        log.info("RAG流式问答: question={}, sessionId={}", question, sessionId);

        if (vectorStoreAdapter == null || embeddingModel == null) {
            log.warn("RAG依赖未注入，回退到普通聊天");
            return chatStream(sessionId, question);
        }

        // 如果没有提供sessionId，生成一个新的
        if (sessionId == null || sessionId.isEmpty()) {
            sessionId = "session-" + sessionCounter.incrementAndGet();
            log.info("生成新的会话ID: {}", sessionId);
        }

        // 获取或创建会话记忆
        ChatMemory memory = sessionMemories.computeIfAbsent(
                sessionId,
                id -> MessageWindowChatMemory.builder()
                        .maxMessages(20)
                        .build()
        );

        // 1. 检索相关文档片段
        List<EmbeddingMatch<TextSegment>> matches = vectorStoreAdapter.search(
                question, maxResults, minScore, embeddingModel);

        // 2. 构建上下文
        String context = matches.isEmpty()
                ? "未找到相关文档内容。请基于你的知识库回答，并告知用户这是基于通用知识的回答。"
                : matches.stream()
                    .map(match -> match.embedded().text())
                    .collect(Collectors.joining("\n\n---\n\n"));

        log.info("检索到 {} 个相关文档片段", matches.size());

        // 3. 添加用户消息到记忆
        memory.add(UserMessage.from(question));

        Utils.printMemory(sessionId,memory);

        String background = sessionBackgrounds.get(sessionId);
        if(background == null){
            background = BACK_GROUND;
            sessionBackgrounds.put(sessionId,background);
        }
        // 4. 构建提示词
        SystemMessage systemMessage = SystemMessage.from(background + context);

        // 5. 使用Sinks创建流式响应
        Sinks.Many<String> sink = Sinks.many().multicast().onBackpressureBuffer();

        // 6. 调用流式LLM
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(systemMessage);
        messages.addAll(memory.messages());

        String finalSessionId = sessionId;
        streamingChatModel.chat(
                messages,
                new dev.langchain4j.model.chat.response.StreamingChatResponseHandler() {

                    @Override
                    public void onPartialResponse(String partialResponse) {
                        //log.info("大模型返回数据消息：sessionId={}, 消息={}", finalSessionId, partialResponse);
                    }

                    @Override
                    public void onCompleteResponse(ChatResponse completeResponse) {
                        // 保存AI回复到记忆
                        memory.add(AiMessage.from(completeResponse.aiMessage().text()));
                        log.info("大模型返回完成消息: sessionId={}, msg={}", finalSessionId, completeResponse);
                        sink.emitNext(completeResponse.aiMessage().text(), Sinks.EmitFailureHandler.FAIL_FAST);
                        sink.emitComplete(Sinks.EmitFailureHandler.FAIL_FAST);
                    }


                    @Override
                    public void onError(Throwable error) {
                        log.error("LLM error", error);
                        sink.emitError(error, Sinks.EmitFailureHandler.FAIL_FAST);
                    }
                }
        );

        // 7. 转为 SSE Flux
        return sink.asFlux()
                .map(data -> ServerSentEvent.<String>builder()
                        .event("message")
                        .data(data)
                        .build());
    }

    /**
     * 清空向量存储
     */
    public void clearVectorStore() {
        if (vectorStoreAdapter != null) {
            log.warn("清空向量存储");
            vectorStoreAdapter.clear();
        }
    }

}
