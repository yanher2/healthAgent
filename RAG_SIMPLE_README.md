# RAG增强检索系统 - 简化版

## 架构设计

系统采用解耦设计，便于迁移到不同的向量数据库：

```
┌─────────────────────────────────────────┐
│          rag.html (Vue前端)            │
│   - 文档上传拖拽                        │
│   - 流式问答界面                        │
└────────────────┬────────────────────────┘
                 │ SSE
┌────────────────▼────────────────────────┐
│       RagController                     │
│   /upload, /ask/stream, /status, /clear│
└────────────────┬────────────────────────┘
                 │
┌────────────────▼────────────────────────┐
│       RagService (简化版)                │
│   - 文档解析与分割                       │
│   - 向量化存储                           │
│   - 流式RAG问答                          │
└────────┬───────────────┬────────────────┘
         │               │
┌────────▼──────┐ ┌──────▼──────────────────┐
│ DocumentParser│ │ VectorStoreAdapter      │
│   Chain       │ │ - InMemoryAdapter       │
│ - Txt/Pdf/Word│ │ - MilvusAdapter (可选)  │
│   /OcrParser  │ │ EmbeddingModel         │
└───────────────┘ └─────────────────────────┘
```

## 核心特性

### 1. 简化设计
- ✅ 移除了所有内部类（RagAssistant、RagAnswer、SourceInfo等）
- ✅ 使用 `StreamingChatModel` 直接生成流式答案
- ✅ 返回 `Flux<String>` 实现SSE流式传输
- ✅ 代码结构清晰，易于维护

### 2. 向量存储抽象
```java
// 接口定义统一操作
public interface VectorStoreAdapter {
    void addDocument(Document doc, DocumentSplitter splitter, EmbeddingModel model);
    List<EmbeddingMatch<TextSegment>> search(String query, int maxResults,
                                              double minScore, EmbeddingModel model);
    void clear();
    int size();
}
```

### 3. 文档解析器链
自动根据文件类型选择解析器：
- `TxtParser` - 纯文本
- `PdfParser` - PDF文档
- `WordParser` - Word文档
- `ImageOcrParser` - 图片OCR

### 4. 流式问答
```java
// RagService
public Flux<String> askStream(String question) {
    // 1. 检索相关文档
    List<EmbeddingMatch<TextSegment>> matches = vectorStoreAdapter.search(...);

    // 2. 构建上下文
    String context = matches.stream()
        .map(match -> match.embedded().text())
        .collect(Collectors.joining("\n\n"));

    // 3. 使用StreamingChatModel生成流式答案
    return Flux.create(sink -> {
        streamingChatModel.generate(List.of(systemMessage, userMessage),
            new StreamingChatResponseHandler() {
                @Override
                public void onPartialResponse(String partialResponse) {
                    sink.next(partialResponse);  // 流式推送
                }
                // ...
            });
    });
}
```

## API接口

### 上传文档
```http
POST /rag/upload
Content-Type: multipart/form-data

参数: file
响应: {"success": true, "fileName": "doc.pdf", "message": "文档上传并索引成功"}
```

### 流式问答
```http
POST /rag/ask/stream
Content-Type: application/json

请求体: {"question": "你的问题"}
响应: SSE流式返回
```

### 存储状态
```http
GET /rag/status
响应: {"status": "上传目录: ..., 向量片段数: 100"}
```

### 清空存储
```http
POST /rag/clear
响应: {"message": "向量存储已清空"}
```

## 切换向量数据库

### 本地内存（默认）
```properties
vector.store.type=inmemory
```

### Milvus（生产环境）
```properties
vector.store.type=milvus
milvus.host=localhost
milvus.port=19530
milvus.collection-name=knowledge_base
milvus.dimension=384
```

## 快速开始

```bash
# 1. 启动应用
mvn spring-boot:run

# 2. 访问前端
http://localhost:8082/rag.html

# 3. 上传文档（TXT/PDF/DOCX/图片）

# 4. 提问，实时查看流式答案
```

## 配置参数

```properties
# 向量存储类型
vector.store.type=inmemory

# 文档分割
rag.max.segment.length=500
rag.max.overlap.length=50

# 检索参数
rag.max.results=5
rag.min.score=0.7

# 上传目录
rag.upload.dir=./uploads

# Tesseract OCR（可选）
tesseract.data.path=
tesseract.language=chi_sim+eng
```

## 前端流式处理

```javascript
// 发送问题并接收流式响应
const response = await fetch('/rag/ask/stream', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ question: userMessage })
});

const reader = response.body.getReader();
const decoder = new TextDecoder('utf-8');

while (true) {
    const { value, done } = await reader.read();
    if (done) break;

    const chunk = decoder.decode(value, { stream: true });
    chunk.split('\n').forEach(line => {
        if (line.startsWith('data:')) {
            const data = line.replace('data:', '').trim();
            if (!data || data === '[DONE]') return;
            // 实时更新UI
            aiMessageContent += data;
        }
    });
}
```

## 技术栈

- **框架**: Spring Boot 3.2.0
- **AI框架**: LangChain4j 1.10.0
- **向量存储**: InMemoryEmbeddingStore / Milvus
- **嵌入模型**: AllMiniLmL6V2 (384维)
- **流式传输**: Flux + SSE
- **前端**: Vue 3 + Fetch API + ReadableStream
- **日志**: SLF4J + Lombok @Slf4j
