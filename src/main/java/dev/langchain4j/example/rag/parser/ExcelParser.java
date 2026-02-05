package dev.langchain4j.example.rag.parser;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Excel文档解析器
 * 使用Apache POI提取Excel文档中的文本内容
 * 支持.xlsx格式（不支持旧版.xls格式）
 * 
 * 解析策略：
 * - 每个工作表单独解析
 * - 每行作为独立文本块
 * - 保留表头信息，将单元格内容按列名标记
 * 
 * @author LangChain4j Example
 */
@Slf4j
@Component
public class ExcelParser implements DocumentParser {
    
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
    
    @Override
    public boolean supports(String fileName) {
        if (fileName == null) return false;
        String lower = fileName.toLowerCase();
        return lower.endsWith(".xlsx");
    }
    
    @Override
    public Document parse(File file) throws DocumentParseException {
        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {
            
            StringBuilder content = new StringBuilder();
            int totalRows = 0;
            int totalCells = 0;
            
            int sheetCount = workbook.getNumberOfSheets();
            log.info("开始解析Excel文档: {}, 工作表数: {}", file.getName(), sheetCount);
            
            for (int i = 0; i < sheetCount; i++) {
                Sheet sheet = workbook.getSheetAt(i);
                String sheetName = sheet.getSheetName();
                
                content.append("【工作表: ").append(sheetName).append("】\n\n");
                
                // 解析表头（第一行）
                Row headerRow = sheet.getRow(0);
                if (headerRow == null) {
                    log.warn("工作表 {} 没有数据，跳过", sheetName);
                    continue;
                }
                
                String[] headers = extractHeaders(headerRow);
                
                // 解析数据行（从第二行开始）
                int firstRow = sheet.getFirstRowNum();
                int lastRow = sheet.getLastRowNum();
                
                for (int rowIndex = firstRow + 1; rowIndex <= lastRow; rowIndex++) {
                    Row row = sheet.getRow(rowIndex);
                    if (row == null) continue;
                    
                    String rowText = extractRow(row, headers);
                    if (!rowText.trim().isEmpty()) {
                        content.append(rowText).append("\n");
                        totalRows++;
                    }
                }
                
                log.info("工作表 {} 解析完成: {} 行", sheetName, totalRows);
            }
            
            totalCells = content.length();
            log.info("Excel文档解析完成: {}, 总行数: {}, 文本长度: {}", 
                    file.getName(), totalRows, totalCells);

            Metadata meta = new Metadata();
            meta.put("file_name", file.getName());
            meta.put("type", "excel");
            meta.put("sheet_count", String.valueOf(sheetCount));
            meta.put("total_rows", String.valueOf(totalRows));

            return Document.from(content.toString(), meta);
                    
        } catch (IOException e) {
            log.error("Excel文档解析失败: {}", file.getName(), e);
            throw new DocumentParseException("无法解析Excel文档: " + file.getName(), e);
        }
    }
    
    /**
     * 提取表头信息
     */
    private String[] extractHeaders(Row headerRow) {
        short lastCellNum = headerRow.getLastCellNum();
        String[] headers = new String[lastCellNum];
        
        for (int i = 0; i < lastCellNum; i++) {
            Cell cell = headerRow.getCell(i);
            headers[i] = getCellValue(cell, String.valueOf(i + 1)); // 默认使用列号作为表头
        }
        
        return headers;
    }
    
    /**
     * 提取行数据
     */
    private String extractRow(Row row, String[] headers) {
        StringBuilder rowText = new StringBuilder();
        int cellCount = 0;
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.getCell(i);
            String value = getCellValue(cell, "");
            
            if (!value.isEmpty()) {
                String header = headers[i];
                rowText.append("  ").append(header).append(": ").append(value).append("\n");
                cellCount++;
            }
        }
        
        return rowText.toString();
    }
    
    /**
     * 获取单元格值
     */
    private String getCellValue(Cell cell, String defaultValue) {
        if (cell == null) {
            return defaultValue;
        }

        CellType cellType = cell.getCellType();
        if (cellType == null) {
            return defaultValue;
        }

        return switch (cellType) {
            case STRING -> cell.getStringCellValue().trim();

            case NUMERIC -> {
                if (DateUtil.isCellDateFormatted(cell)) {
                    yield DATE_FORMAT.format(cell.getDateCellValue());
                } else {
                    double v = cell.getNumericCellValue();
                    yield (v == (long) v)
                            ? String.valueOf((long) v)
                            : String.valueOf(v);
                }
            }

            case FORMULA -> {
                CellType cachedType = cell.getCachedFormulaResultType();
                yield switch (cachedType) {
                    case NUMERIC -> {
                        if (DateUtil.isCellDateFormatted(cell)) {
                            yield DATE_FORMAT.format(cell.getDateCellValue());
                        } else {
                            double v = cell.getNumericCellValue();
                            yield (v == (long) v)
                                    ? String.valueOf((long) v)
                                    : String.valueOf(v);
                        }
                    }
                    case STRING -> cell.getStringCellValue();
                    case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
                    default -> defaultValue;
                };
            }

            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());

            case BLANK -> defaultValue;

            default -> defaultValue;
        };
    }
}
