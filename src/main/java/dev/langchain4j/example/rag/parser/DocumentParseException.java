package dev.langchain4j.example.rag.parser;

/**
 * 文档解析异常
 * 
 * @author LangChain4j Example
 */
public class DocumentParseException extends Exception {
    
    public DocumentParseException(String message) {
        super(message);
    }
    
    public DocumentParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
