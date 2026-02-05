package dev.langchain4j.example.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;

import java.util.List;

/**
 * 向量存储适配器接口
 * 封装所有向量数据库操作的抽象层，便于迁移到不同的向量数据库实现
 * 
 * @author LangChain4j Example
 */
public interface VectorStoreAdapter {
    
    /**
     * 添加文档到向量存储
     * 
     * @param document 要添加的文档
     * @param splitter 文档分割器
     * @param embeddingModel 嵌入模型
     */
    void addDocument(Document document, DocumentSplitter splitter, EmbeddingModel embeddingModel);


    /**
     * 在向量存储中搜索相关内容
     * 
     * @param query 查询文本
     * @param maxResults 最大返回结果数
     * @param minScore 最小相似度分数
     * @param embeddingModel 嵌入模型
     * @return 匹配的文本段列表
     */
    List<EmbeddingMatch<TextSegment>> search(String query, int maxResults, double minScore, EmbeddingModel embeddingModel);
    
    /**
     * 清空向量存储
     */
    void clear();

}