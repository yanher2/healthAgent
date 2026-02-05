package dev.langchain4j.example.rag;

import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.bgesmallzhv15.BgeSmallZhV15EmbeddingModel;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RAG功能配置类
 *
 * @author LangChain4j Example
 */
@Configuration
public class RagConfig {

    /**
     * 配置嵌入模型
     * 使用 BGE-small-zh-v1.5 中文嵌入模型
     * 特点：
     * - 512维向量（比AllMiniLM的384维更精细）
     * - 中文语义理解能力更强
     * - 智谱AI开源，在C-MTEB排行榜表现优异
     * - 支持中英文混合场景
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        return new BgeSmallZhV15EmbeddingModel();
    }
}
