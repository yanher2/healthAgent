package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import lombok.extern.slf4j.Slf4j;
import org.mozilla.universalchardet.UniversalDetector;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * TXT文档解析器
 * 提取纯文本文件内容
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class TxtParser implements DocumentParser {
    
    @Override
    public boolean supports(String fileName) {
        return fileName != null && fileName.toLowerCase().endsWith(".txt");
    }
    
    @Override
    public Document parse(File file) throws DocumentParseException {
        try {
            // 检测文件编码
            Charset charset = detectCharset(file);
            log.debug("检测到文件编码: {} ({})", file.getName(), charset.name());
            
            // 使用检测到的编码读取文件
            try (BufferedReader reader = Files.newBufferedReader(file.toPath(), charset)) {
                StringBuilder text = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    text.append(line).append("\n");
                }
                
                log.info("TXT文档解析完成: {}, 文本长度: {}", file.getName(), text.length());

                Metadata meta = new Metadata();
                meta.put("file_name", file.getName());
                meta.put("charset", charset.name());

                return Document.from(text.toString(), meta);
            }
        } catch (IOException e) {
            log.error("TXT文档解析失败: {}", file.getName(), e);
            throw new DocumentParseException("无法解析TXT文件: " + file.getName(), e);
        }
    }
    
    /**
     * 自动检测文件字符编码
     * 支持: UTF-8, GB2312, GBK, Big5, Shift-JIS, EUC-KR等
     */
    private Charset detectCharset(File file) throws IOException {
        UniversalDetector detector = new UniversalDetector(null);
        byte[] buffer = new byte[4096];
        
        try (FileInputStream fis = new FileInputStream(file)) {
            int nread;
            while ((nread = fis.read(buffer)) > 0 && !detector.isDone()) {
                detector.feed(buffer, 0, nread);
            }
        }
        
        detector.dataEnd();
        String detectedCharset = detector.getDetectedCharset();
        
        // 如果检测失败，使用UTF-8作为默认编码
        if (detectedCharset == null || detectedCharset.isEmpty()) {
            log.warn("无法检测文件编码: {}，使用默认UTF-8", file.getName());
            return StandardCharsets.UTF_8;
        }
        
        try {
            return Charset.forName(detectedCharset);
        } catch (IllegalArgumentException e) {
            log.warn("检测到的编码不支持: {}，使用默认UTF-8", detectedCharset);
            return StandardCharsets.UTF_8;
        }
    }
}
