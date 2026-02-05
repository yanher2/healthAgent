package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;

/**
 * Word文档解析器
 * 使用Apache POI提取Word文档中的文本内容
 * 支持.docx格式（不支持旧版.doc格式）
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class WordParser implements DocumentParser {
    
    @Override
    public boolean supports(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(".docx");
    }
    
    @Override
    public Document parse(File file) throws DocumentParseException {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            
            StringBuilder text = new StringBuilder();
            List<XWPFParagraph> paragraphs = document.getParagraphs();
            
            for (XWPFParagraph paragraph : paragraphs) {
                text.append(paragraph.getText()).append("\n");
            }
            
            log.info("Word文档解析完成: {}, 段落数: {}, 文本长度: {}", 
                    file.getName(), paragraphs.size(), text.length());

            Metadata meta = new Metadata();
            meta.put("file_name", file.getName());

            return Document.from(text.toString(),meta);
        } catch (IOException e) {
            log.error("Word文档解析失败: {}", file.getName(), e);
            throw new DocumentParseException("无法解析Word文档: " + file.getName(), e);
        }
    }
}
