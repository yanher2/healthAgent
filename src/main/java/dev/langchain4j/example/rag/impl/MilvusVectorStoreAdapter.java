/*
package dev.langchain4j.example.rag.impl;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.example.rag.VectorStoreAdapter;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.milvus.MilvusEmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import io.milvus.param.ConnectParam;
import io.milvus.param.RetryParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

*/
/**
 * Milvus向量存储适配器实现
 * 适用于生产环境，支持大规模向量检索
 * 
 * 配置示例:
 * vector.store.type=milvus
 * milvus.host=localhost
 * milvus.port=19530
 * milvus.collection-name=knowledge_base
 * milvus.dimension=384
 * 
 * @author LangChain4j Example
 *//*

@Slf4j
@Component
@ConditionalOnProperty(name = "vector.store.type", havingValue = "milvus")
public class MilvusVectorStoreAdapter implements VectorStoreAdapter {
    
    private final MilvusEmbeddingStore embeddingStore;
    
    public MilvusVectorStoreAdapter(MilvusConfig config) {
        ConnectParam connectParam = ConnectParam.newBuilder()
                .withHost(config.getHost())
                .withPort(config.getPort())
                .withCollectionName(config.getCollectionName())
                .withToken(config.getToken())
                .withIdleTimeout(30, TimeUnit.SECONDS)
                .withConnectTimeout(10, TimeUnit.SECONDS)
                .withKeepAliveTimeout(30L, TimeUnit.SECONDS)
                .withRetryPolicy(RetryParam.newBuilder()
                        .maxRetry(3)
                        .build())
                .build();
        
        this.embeddingStore = MilvusEmbeddingStore.builder()
                .connectParam(connectParam)
                .dimension(config.getDimension())
                .build();
        
        log.info("Milvus向量存储初始化完成: {}:{}", config.getHost(), config.getPort());
    }
    
    @Override
    public void addDocument(Document document, DocumentSplitter splitter, EmbeddingModel embeddingModel) {
        log.info("添加文档到Milvus: {}", document.metadata("file_name"));
        List<TextSegment> segments = splitter.split(document);
        embeddingStore.addAll(embeddingModel.embedAll(segments).content(), segments);
        log.info("文档已添加到Milvus，共 {} 个文本段", segments.size());
    }
    
    @Override
    public void addDocuments(List<Document> documents, DocumentSplitter splitter, EmbeddingModel embeddingModel) {
        log.info("批量添加 {} 个文档到Milvus", documents.size());
        for (Document document : documents) {
            addDocument(document, splitter, embeddingModel);
        }
    }
    
    @Override
    public void addSegment(TextSegment segment, EmbeddingModel embeddingModel) {
        embeddingStore.add(embeddingModel.embed(segment).content(), segment);
    }
    
    @Override
    public List<EmbeddingMatch<TextSegment>> search(String query, int maxResults, 
                                                     double minScore, EmbeddingModel embeddingModel) {
        log.debug("Milvus搜索查询: {}, 最大结果数: {}, 最小分数: {}", query, maxResults, minScore);
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(embeddingModel.embed(query).content())
                .maxResults(maxResults)
                .minScore(minScore)
                .build();
        return embeddingStore.search(request).matches();
    }
    
    @Override
    public void clear() {
        log.warn("清空Milvus集合数据");
        // 注意：Milvus需要通过flush或删除集合来实现
        // 这里仅记录日志，实际操作需要根据Milvus版本选择合适的方法
    }
    
    @Override
    public int size() {
        // Milvus需要通过查询collection统计数量
        // 实现略
        return 0;
    }
}
*/
