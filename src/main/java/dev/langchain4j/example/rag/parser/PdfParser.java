package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;

/**
 * PDF文档解析器
 * 使用Apache PDFBox提取PDF中的文本内容
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class PdfParser implements DocumentParser {
    
    @Override
    public boolean supports(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(".pdf");
    }
    
    @Override
    public Document parse(File file) throws DocumentParseException {
        try (PDDocument document = PDDocument.load(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            
            log.info("PDF解析完成: {}, 页数: {}, 文本长度: {}", 
                    file.getName(), document.getNumberOfPages(), text.length());
            Metadata meta = new Metadata();
            meta.put("file_name", file.getName());

            return Document.from(text,meta);
        } catch (IOException e) {
            log.error("PDF解析失败: {}", file.getName(), e);
            throw new DocumentParseException("无法解析PDF文件: " + file.getName(), e);
        }
    }
}
