package dev.langchain4j.example.lowlevel;

import dev.langchain4j.http.client.spring.restclient.SpringRestClientBuilder;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.Duration;

/**
 * AI服务ChatModel配置
 * 用于@AiService和自定义记忆服务的ChatModel Bean
 */
@Configuration
public class AiServiceChatModelConfig {

    @Value("${tencent.cloud.api-key}")
    private String apiKey;

    @Value("${tencent.cloud.base-url}")
    private String baseUrl;

    @Value("${tencent.cloud.model-name}")
    private String modelName;

    /**
     * 普通 ChatModel（用于非流式 @AiService 和记忆服务）
     */
    @Bean
    public ChatModel chatModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.2)
                .maxTokens(2000)
                .timeout(Duration.ofSeconds(60))
                .httpClientBuilder(new SpringRestClientBuilder())
                .build();
    }

    @Bean
    public ChatModel rankChatModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.0)
                .maxTokens(2000)
                .timeout(Duration.ofSeconds(60))
                .httpClientBuilder(new SpringRestClientBuilder())
                .build();
    }

    /**
     * 流式 ChatModel（用于流式 @AiService 和记忆服务）
     */
    @Bean
    @Primary
    public StreamingChatModel streamingChatModel() {
        return OpenAiStreamingChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .temperature(0.2)
                .maxTokens(2000)
                .timeout(Duration.ofSeconds(120))
                .httpClientBuilder(new SpringRestClientBuilder())
                .build();
    }
}
