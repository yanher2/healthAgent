package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.ITesseract;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * 图片OCR解析器
 * 使用Tesseract OCR提取图片中的文本内容
 * 支持格式: jpg, jpeg, png, bmp, gif
 * 
 * 注意: 需要安装Tesseract OCR引擎
 * Windows下载: https://github.com/UB-Mannheim/tesseract/wiki
 * 配置: tessdata.data.path指定tessdata目录
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class ImageOcrParser implements DocumentParser {
    
    @Value("${tesseract.data.path}")
    private String tessdataPath;
    
    @Value("${tesseract.language:chi_sim+eng}")
    private String language;
    
    private ITesseract tesseract;
    
    public ImageOcrParser() {
        this.tesseract = new Tesseract();
    }
    
    @Override
    public boolean supports(String fileName) {
        if (fileName == null) return false;
        String lower = fileName.toLowerCase();
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || 
               lower.endsWith(".png") || lower.endsWith(".bmp") || lower.endsWith(".gif");
    }
    
    @Override
    public Document parse(File file) throws DocumentParseException {
        try {
            // 配置Tesseract
            if (tessdataPath != null && !tessdataPath.isEmpty()) {
                tesseract.setDatapath(tessdataPath);
            }
            tesseract.setLanguage(language);
            
            log.info("开始OCR识别: {}, 语言: {}", file.getName(), language);
            long startTime = System.currentTimeMillis();
            
            // OCR识别
            String text = tesseract.doOCR(file);
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("OCR识别完成: {}, 文本长度: {}, 耗时: {}ms", 
                    file.getName(), text.length(), duration);

            Metadata meta = new Metadata();
            meta.put("file_name", file.getName());
            meta.put("source", "ocr");
            return Document.from(text,meta);
            
        } catch (TesseractException e) {
            log.error("OCR识别失败: {}", file.getName(), e);
            throw new DocumentParseException("无法OCR识别图片: " + file.getName(), e);
        }
    }
}
