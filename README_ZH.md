# Spring Boot LangChain4j + Vue3 聊天应用

本项目集成了LangChain4j框架，支持OpenAI和腾讯云混元大语言模型的流式对话功能。

## 项目结构

```
spring-boot-example/
├── src/main/java/dev/langchain4j/example/lowlevel/
│   ├── ChatModelController.java        # OpenAI流式聊天控制器
│   ├── TencentChatController.java      # 腾讯混元流式聊天控制器
│   └── TencentCloudConfig.java          # 腾讯云配置类
├── src/main/resources/
│   ├── static/
│   │   └── index.html                  # Vue3前端页面
│   └── application.properties          # 配置文件
├── pom.xml                             # Maven依赖
```

## 依赖说明

已添加的关键依赖：

### Maven依赖 (pom.xml)
```xml
<!-- LangChain4j核心 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-open-ai</artifactId>
</dependency>

<!-- 响应式支持 -->
<dependency>
    <groupId>dev.langchain4j</groupId>
    <artifactId>langchain4j-reactor</artifactId>
</dependency>

<!-- WebFlux用于SSE -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- OkHttp HTTP客户端（用于腾讯云API） -->
<dependency>
    <groupId>com.squareup.okhttp3</groupId>
    <artifactId>okhttp</artifactId>
    <version>4.12.0</version>
</dependency>
<dependency>
    <groupId>com.squareup.okhttp3</groupId>
    <artifactId>okhttp-sse</artifactId>
    <version>4.12.0</version>
</dependency>
```

## 配置说明

### 1. OpenAI配置

在 `application.properties` 中配置：

```properties
# OpenAI API Key
langchain4j.open-ai.chat-model.api-key=${OPENAI_API_KEY:}
langchain4j.open-ai.streaming-chat-model.api-key=${OPENAI_API_KEY:}
```

### 2. 腾讯混元配置

在 `application.properties` 中配置：

```properties
# 腾讯云API配置
tencent.cloud.api-key=${TENCENT_API_KEY:}
tencent.cloud.base-url=https://hunyuan.tencentcloudapi.com/v1
tencent.cloud.model-name=hunyuan-pro
tencent.cloud.temperature=0.7
tencent.cloud.max-tokens=2000
tencent.cloud.timeout=60
```

### 3. 切换模型提供商

设置环境变量或配置项：

```properties
# 使用OpenAI（默认）
chat.model.provider=openai

# 使用腾讯混元
chat.model.provider=tencent
```

## API接口

### OpenAI接口
- `GET /model` - 非流式聊天
- `GET /model/stream` - 流式聊天（SSE）

### 腾讯混元接口
- `GET /tencent/stream` - 流式聊天（SSE）
- `GET /tencent/stream/emitter` - 流式聊天（Spring SSEEmitter）

## 使用方法

### 1. 设置环境变量

```bash
# Windows PowerShell
$env:OPENAI_API_KEY="your-openai-api-key"
$env:TENCENT_API_KEY="your-tencent-api-key"

# Linux/Mac
export OPENAI_API_KEY="your-openai-api-key"
export TENCENT_API_KEY="your-tencent-api-key"
```

### 2. 启动应用

```bash
mvnw spring-boot:run
```

### 3. 访问前端

打开浏览器访问：`http://localhost:8082/index.html`

### 4. 选择模型

在前端页面顶部的模型选择器中选择：
- **OpenAI** - 使用OpenAI模型
- **腾讯混元** - 使用腾讯云混元模型

## 前端功能

- ✅ Vue3 + Composition API
- ✅ SSE流式消息接收
- ✅ 实时消息显示
- ✅ 模型切换
- ✅ 错误处理
- ✅ 响应式设计

## 代码修复说明

### 修复问题1：ChatModelController错误调用

**问题**：`streamingChatModel.generate()`方法调用方式不正确

**修复**：使用正确的ResponseHandler回调接口：

```java
streamingChatModel.generate(message, new ResponseHandler<TokenStream>() {
    @Override
    public void onNext(String token) {
        sink.next(ServerSentEvent.<String>builder().data(token).build());
    }

    @Override
    public void onComplete(Response<TokenStream> response) {
        sink.complete();
    }

    @Override
    public void onError(Throwable error) {
        sink.error(error);
    }
});
```

### 修复问题2：添加腾讯云依赖和配置

**修复**：
1. 添加了OkHttp和OkHttp-SSE依赖
2. 创建了`TencentChatController`用于腾讯云API调用
3. 创建了`TencentCloudConfig`配置类
4. 更新了application.properties支持腾讯云配置

## 测试

### 测试OpenAI接口

```bash
curl "http://localhost:8082/model/stream?message=Hello"
```

### 测试腾讯混元接口

```bash
curl "http://localhost:8082/tencent/stream?message=你好"
```

## 注意事项

1. 确保已获取相应模型的API Key
2. 腾讯混元API使用OpenAI兼容接口格式
3. SSE连接默认超时时间为60秒
4. 前端需要支持SSE的浏览器

## 故障排查

### 连接失败
- 检查API Key是否正确
- 确认网络连接正常
- 查看后端日志

### 流式响应中断
- 检查超时配置
- 确认API返回格式正确
- 查看浏览器控制台错误
