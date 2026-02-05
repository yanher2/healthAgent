package dev.langchain4j.example.rag.impl;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Milvus配置类
 * 从application.properties读取配置
 * 
 * @author LangChain4j Example
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "milvus")
public class MilvusConfig {
    
    /**
     * Milvus服务器地址
     */
    private String host = "localhost";
    
    /**
     * Milvus端口
     */
    private int port = 19530;
    
    /**
     * 集合名称
     */
    private String collectionName = "knowledge_base";
    
    /**
     * 向量维度（与嵌入模型匹配）
     * AllMiniLmL6V2模型: 384维
     */
    private int dimension = 384;
    
    /**
     * 认证Token（可选）
     */
    private String token = "";
    
    /**
     * 数据库名称（可选）
     */
    private String databaseName = "default";
}
