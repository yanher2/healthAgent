package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;

import java.io.File;

/**
 * 文档解析器接口
 * 定义解析各种格式文档的统一接口
 * 
 * @author LangChain4j Example
 */
public interface DocumentParser {
    
    /**
     * 判断是否支持该文件类型
     * 
     * @param fileName 文件名
     * @return 是否支持
     */
    boolean supports(String fileName);
    
    /**
     * 解析文档
     * 
     * @param file 文件对象
     * @return 解析后的文档
     * @throws DocumentParseException 解析失败时抛出
     */
    Document parse(File file) throws DocumentParseException;
}
