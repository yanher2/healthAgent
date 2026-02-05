package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 文档解析器链
 * 根据文件类型自动选择合适的解析器
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class DocumentParserChain {
    
    private final List<DocumentParser> parsers;
    
    @Autowired
    public DocumentParserChain(List<DocumentParser> parsers) {
        this.parsers = new ArrayList<>(parsers);
        // 按优先级排序（先匹配具体格式，后匹配通用格式）
        this.parsers.sort(Comparator.comparingInt(this::getPriority));
        log.info("初始化文档解析器链，共 {} 个解析器", this.parsers.size());
    }
    
    /**
     * 解析文档
     * 
     * @param file 文件对象
     * @return 解析后的文档
     * @throws DocumentParseException 如果没有合适的解析器或解析失败
     */
    public Document parse(File file) throws DocumentParseException {
        String fileName = file.getName();
        
        for (DocumentParser parser : parsers) {
            if (parser.supports(fileName)) {
                log.info("使用解析器: {} 处理文件: {}", 
                        parser.getClass().getSimpleName(), fileName);
                return parser.parse(file);
            }
        }
        
        throw new DocumentParseException("不支持的文件类型: " + fileName);
    }
    
    /**
     * 获取解析器优先级
     * 数值越小优先级越高
     */
    private int getPriority(DocumentParser parser) {
        String className = parser.getClass().getSimpleName();
        if (className.contains("Pdf")) return 1;
        if (className.contains("Excel")) return 2;
        if (className.contains("Word")) return 3;
        if (className.contains("Image")) return 4;
        if (className.contains("Txt")) return 5;
        return 99;
    }
    
    /**
     * 检查是否支持该文件类型
     */
    public boolean supports(String fileName) {
        for (DocumentParser parser : parsers) {
            if (parser.supports(fileName)) {
                return true;
            }
        }
        return false;
    }
}
