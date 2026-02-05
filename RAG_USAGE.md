# RAG增强检索系统使用指南

## 系统架构

本系统采用分层架构设计，实现了向量数据库与具体实现的解耦，便于后续无缝迁移到Milvus等向量数据库。

```
┌─────────────────────────────────────────────────────────────┐
│                        前端界面 (rag.html)                    │
│                    - 文档上传拖拽区                           │
│                    - 智能问答聊天界面                          │
└──────────────────────────┬──────────────────────────────────┘
                           │ REST API
┌──────────────────────────▼──────────────────────────────────┐
│                MemoryChatController (REST API)                │
│          /rag/upload, /rag/ask/stream, /rag/status           │
└──────────────────────────┬──────────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────────┐
│                MemoryChatService (业务层)                    │
│          - 文档解析与分割                                     │
│          - 向量化与存储                                       │
│          - RAG问答生成                                        │
│          - 会话记忆管理                                       │
└────────────────────┬──────────────┬──────────────────────────┘
                     │              │
┌────────────────────▼──────┐ ┌────▼──────────────────────────┐
│  DocumentParserChain      │ │  VectorStoreAdapter           │
│  - PdfParser              │ │  - InMemoryVectorStoreAdapter │
│  - WordParser             │ │  - MilvusVectorStoreAdapter  │
│  - TxtParser              │ │                              │
│  - ImageOcrParser         │ │  EmbeddingModel              │
└───────────────────────────┘ │  (BgeSmallZhiV15 - 512维)     │
                              └───────────────────────────────┘
```

## 核心组件说明

### 1. VectorStoreAdapter (向量存储适配器接口)

**文件位置**: `dev.langchain4j.example.rag.VectorStoreAdapter`

定义了向量数据库操作的抽象接口，包括：
- `addDocument()` - 添加单个文档
- `addDocuments()` - 批量添加文档
- `addSegment()` - 添加文本段
- `search()` - 向量相似度搜索
- `clear()` - 清空存储
- `size()` - 获取存储大小

### 2. 实现类

#### InMemoryVectorStoreAdapter
- 使用 `InMemoryEmbeddingStore`，基于内存的向量存储
- 适用于开发、测试环境
- 优点：简单、快速、无需额外部署
- 缺点：数据不持久化、内存占用大

#### MilvusVectorStoreAdapter
- 使用 `MilvusEmbeddingStore`，连接Milvus向量数据库
- 适用于生产环境
- 优点：支持海量数据、高性能、可扩展
- 缺点：需要部署Milvus服务

### 3. DocumentParser (文档解析器接口)

**文件位置**: `dev.langchain4j.example.rag.parser.DocumentParser`

支持的文档格式：
- **TxtParser** - `.txt` 纯文本
- **PdfParser** - `.pdf` PDF文档
- **WordParser** - `.docx` Word文档
- **ExcelParser** - `.xlsx` Excel表格（新增）
- **ImageOcrParser** - `.jpg, .png` 图片OCR识别

### 4. DocumentParserChain (解析器链)

自动根据文件扩展名选择合适的解析器，支持优先级排序：
1. PDF
2. Excel
3. Word
4. 图片OCR
4. TXT

### 5. 嵌入模型

使用 **BGE-small-zh-v1.5**（智谱AI开源）
- **向量维度**: 512维（比AllMiniLM的384维更精细）
- **语言**: 专为中文优化，同时支持英文
- **性能**: 在C-MTEB中文排行榜表现优异
- **特点**: 模型轻量（~70MB），本地部署即可运行

**模型对比**:

| 模型 | 维度 | 大小 | 中文性能 | 英文性能 | 推荐场景 |
|------|------|------|----------|----------|----------|
| BGE-small-zh-v1.5 | 512 | 70MB | ⭐⭐⭐⭐⭐ | ⭐⭐⭐⭐ | 中文为主，兼顾英文 |
| AllMiniLM-L6-v2 | 384 | 80MB | ⭐⭐⭐ | ⭐⭐⭐⭐ | 英文为主 |
| BGE-base-en | 768 | 400MB | ⭐⭐ | ⭐⭐⭐⭐⭐ | 英文专业场景 |

## 快速开始

### 1. 本地内存模式（默认配置）

无需额外配置，直接启动应用：

```bash
mvn spring-boot:run
```

访问 http://localhost:8082/rag.html

### 2. 上传文档

支持拖拽或点击上传以下格式：
- 纯文本文件 (.txt)
- PDF文档 (.pdf)
- Word文档 (.docx)
- 图片文件 (.jpg, .png, .bmp, .gif)

### 3. 问答

在输入框中提问，系统会：
1. 将问题向量化
2. 在向量库中搜索相关文档片段
3. 将问题和上下文发送给LLM
4. 返回带有来源引用的答案

## 切换向量数据库

### 切换到Milvus

1. **安装Milvus**

使用Docker安装Milvus：
```bash
docker run -d --name milvus-standalone \
  -p 19530:19530 \
  -p 9091:9091 \
  -v ${PWD}/volumes/milvus:/var/lib/milvus \
  milvusdb/milvus:latest
```

2. **修改配置**

在 `application.properties` 中：
```properties
vector.store.type=milvus
milvus.host=localhost
milvus.port=19530
milvus.collection-name=knowledge_base
milvus.dimension=384
```

3. **添加依赖**

在 `pom.xml` 中取消注释：
```xml
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-milvus</artifactId>
    <version>1.10.0</version>
</dependency>
```

4. **重启应用**

应用会自动使用 `MilvusVectorStoreAdapter`

### 切换回内存模式

```properties
vector.store.type=inmemory
```

## OCR配置（可选）

如需使用图片OCR功能：

1. **安装Tesseract OCR**

- Windows: https://github.com/UB-Mannheim/tesseract/wiki
- Linux: `sudo apt-get install tesseract-ocr tesseract-ocr-chi-sim`
- macOS: `brew install tesseract tesseract-lang`

2. **配置tessdata路径**

在 `application.properties` 中设置：
```properties
# Windows示例
tesseract.data.path=C:\Program Files\Tesseract-OCR\tessdata

# Linux示例
tesseract.data.path=/usr/share/tesseract-ocr/4.00/tessdata

# macOS示例
tesseract.data.path=/usr/local/share/tessdata

# 识别语言：中文+英文
tesseract.language=chi_sim+eng
```

## API接口

### 上传文档
```
POST /rag/upload
Content-Type: multipart/form-data

参数: file (文件)
```

### 批量上传
```
POST /rag/upload/batch
Content-Type: multipart/form-data

参数: files (多文件)
```

### 问答
```
POST /rag/ask
Content-Type: application/json

请求体:
{
  "question": "你的问题"
}

响应:
{
  "answer": "答案内容",
  "sources": [
    {
      "fileName": "文档名.pdf",
      "score": 0.85,
      "preview": "相关文本片段预览..."
    }
  ]
}
```

### 存储状态
```
GET /rag/status

响应:
{
  "segmentCount": 150,
  "uploadDir": "D:\\workspace\\...\\uploads"
}
```

### 清空存储
```
POST /rag/clear
```

### 健康检查
```
GET /rag/health
```

## 配置参数说明

```properties
# 向量存储类型
vector.store.type=inmemory  # inmemory | milvus

# 文档分割配置
rag.max.segment.length=500      # 最大分段长度
rag.max.overlap.length=50       # 分段重叠长度

# 检索配置
rag.max.results=5               # 返回最大结果数
rag.min.score=0.7               # 最小相似度阈值

# 上传目录
rag.upload.dir=./uploads
```

## 扩展新的向量数据库

如需支持其他向量数据库（如Pinecone、Chroma等）：

1. 创建新的适配器类实现 `VectorStoreAdapter` 接口
2. 添加 `@ConditionalOnProperty` 注解指定配置条件
3. 在 `application.properties` 中配置相关参数

示例：
```java
@Component
@ConditionalOnProperty(name = "vector.store.type", havingValue = "pinecone")
public class PineconeVectorStoreAdapter implements VectorStoreAdapter {
    // 实现接口方法
}
```

## 注意事项

1. **Tesseract OCR**: 必须正确配置 `tessdata.data.path`，否则图片识别会失败
2. **向量维度**: Milvus的 `dimension` 必须与嵌入模型匹配
   - AllMiniLmL6V2: 384维
   - 如更换嵌入模型，需要相应修改维度
3. **文件大小**: 建议单个文档不超过10MB
4. **并发限制**: 同时上传大量文档时，建议分批处理

## 故障排查

### 问题1: Tesseract OCR失败
```
解决方案:
1. 检查Tesseract是否正确安装
2. 验证tessdata路径配置
3. 确保下载了中文语言包
```

### 问题2: Milvus连接失败
```
解决方案:
1. 确认Milvus服务已启动
2. 检查host和port配置
3. 验证防火墙设置
```

### 问题3: 搜索结果不准确
```
解决方案:
1. 降低 min.score 阈值（如从0.7降到0.5）
2. 增加 max.results 数量
3. 调整 segment.length（500→300）
```

## 性能优化建议

1. **生产环境使用Milvus**
2. **文档分割**: 根据文档类型调整分段长度
   - 技术文档: 300-500字符
   - 小说/故事: 800-1200字符
3. **嵌入模型**: 可更换更强大的模型（如E5）
4. **缓存**: 对频繁查询的问题添加缓存层

## 技术栈

- **框架**: Spring Boot 3.2.0
- **AI框架**: LangChain4j 1.10.0
- **向量存储**: InMemoryEmbeddingStore / Milvus
- **嵌入模型**: AllMiniLmL6V2 (384维)
- **文档解析**: Apache PDFBox, Apache POI, Tesseract OCR
- **前端**: Vue 3 + Fetch API
- **日志**: SLF4J + Lombok @Slf4j
