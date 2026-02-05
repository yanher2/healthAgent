# Lombok @Slf4j 使用说明

## 📋 已完成的配置

### 1. pom.xml 中添加了 Lombok 依赖

```xml
<!-- Lombok - 支持 @Slf4j 注解 -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <optional>true</optional>
</dependency>
```

### 2. 已在以下类中添加 @Slf4j 注解和日志记录

#### MemoryChatService.java
- ✅ 添加了 `@Slf4j` 注解
- ✅ 导入了 `lombok.extern.slf4j.Slf4j`
- ✅ 在关键方法中添加了日志记录

#### MemoryChatController.java
- ✅ 添加了 `@Slf4j` 注解
- ✅ 导入了 `lombok.extern.slf4j.Slf4j`
- ✅ 在API端点添加了日志记录

#### TencentChatController.java
- ✅ 添加了 `@Slf4j` 注解
- ✅ 导入了 `lombok.extern.slf4j.Slf4j`
- ✅ 替换了 `System.out.println` 为 `log.info()`
- ✅ 添加了错误日志记录

#### ChatModelController.java
- ✅ 添加了 `@Slf4j` 注解
- ✅ 导入了 `lombok.extern.slf4j.Slf4j`
- ✅ 添加了请求和响应日志
- ✅ 完善了流式聊天的实现

## 🚀 使用方法

### 1. 基本用法

```java
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class MyService {
    
    public void doSomething() {
        // 信息日志
        log.info("这是一条信息日志");
        
        // 调试日志
        log.debug("这是一条调试日志");
        
        // 警告日志
        log.warn("这是一条警告日志");
        
        // 错误日志
        log.error("这是一条错误日志");
    }
}
```

### 2. 参数化日志（推荐）

```java
@Slf4j
public class MyService {
    
    public void process(String userId, int count) {
        // 使用占位符，性能更好
        log.info("处理用户请求: userId={}, count={}", userId, count);
        
        // 只在需要时才进行字符串拼接
        log.debug("详细处理信息: userId={}", userId, new Exception("用于堆栈跟踪"));
    }
}
```

### 3. 异常日志

```java
@Slf4j
public class MyService {
    
    public void riskyOperation() {
        try {
            // 可能抛出异常的代码
            doSomethingRisky();
        } catch (Exception e) {
            // 记录异常堆栈
            log.error("操作失败", e);
        }
    }
}
```

## 📊 日志级别说明

| 级别 | 用途 | 示例 |
|------|------|------|
| **ERROR** | 错误信息，需要立即处理 | log.error("数据库连接失败", e) |
| **WARN** | 警告信息，可能存在问题 | log.warn("缓存命中率低于预期: {}", rate) |
| **INFO** | 重要业务流程信息 | log.info("用户登录成功: userId={}", userId) |
| **DEBUG** | 调试信息，用于问题排查 | log.debug("处理请求参数: {}", params) |
| **TRACE** | 更详细的调试信息 | log.trace("方法调用: method={}, args={}", method, args) |

## ⚙️ 配置日志级别

在 `application.properties` 中配置：

```properties
# 全局日志级别
logging.level.root=INFO

# 特定包的日志级别
logging.level.dev.langchain4j.example=DEBUG
logging.level.dev.langchain4j.example.aiservice=DEBUG
logging.level.dev.langchain4j.example.lowlevel=DEBUG

# LangChain4j 日志级别
logging.level.dev.langchain4j=INFO

# Spring 框架日志级别
logging.level.org.springframework=INFO
logging.level.org.springframework.web=INFO

# HTTP 客户端日志（可选）
logging.level.okhttp3=WARN
```

## 📝 日志输出示例

### 控制台输出示例

```
2026-01-08 10:30:45.123  INFO 12345 --- [nio-8082-exec-1] d.l.e.aiservice.MemoryChatService  : 创建新会话: session-1, 背景设定: 你是一个专业的编程助手
2026-01-08 10:30:45.234  INFO 12345 --- [nio-8082-exec-1] d.l.e.lowlevel.MemoryChatController : 创建新会话请求: background=你是一个专业的编程助手
2026-01-08 10:30:50.567  INFO 12345 --- [nio-8082-exec-2] d.l.e.aiservice.MemoryChatService  : 收到流式聊天请求: sessionId=session-1, userMessage=如何使用Java?
2026-01-08 10:30:55.890  DEBUG 12345 --- [nio-8082-exec-2] d.l.e.aiservice.MemoryChatService  : 添加用户消息到记忆: sessionId=session-1, 消息数=2
2026-01-08 10:31:00.123  INFO 12345 --- [nio-8082-exec-2] d.l.e.aiservice.MemoryChatService  : 流式聊天完成: sessionId=session-1, 响应长度=256
```

## 🔧 IDEA 配置（如果看不到日志）

如果IDEA没有识别到 `@Slf4j` 注解：

### 方法 1：安装 Lombok 插件
1. 打开 IDEA 设置：`File` → `Settings`
2. 选择 `Plugins`
3. 搜索 `Lombok`
4. 安装 `Lombok Plugin`
5. 重启 IDEA

### 方法 2：启用注解处理
1. 打开 IDEA 设置：`File` → `Settings`
2. 选择 `Build, Execution, Deployment` → `Compiler` → `Annotation Processors`
3. 勾选 `Enable annotation processing`
4. 点击 `Apply` 和 `OK`
5. 执行 `Build` → `Rebuild Project`

### 方法 3：重新导入 Maven 项目
1. 右键点击项目根目录
2. 选择 `Maven` → `Reload Project`
3. 等待依赖下载完成

## 📚 代码示例对比

### 之前（使用 System.out.println）

```java
@RestController
public class MyController {
    
    public void process() {
        System.out.println("开始处理");
        try {
            doSomething();
            System.out.println("处理完成");
        } catch (Exception e) {
            System.out.println("处理失败: " + e.getMessage());
        }
    }
}
```

### 现在（使用 @Slf4j）

```java
@Slf4j
@RestController
public class MyController {
    
    public void process() {
        log.info("开始处理");
        try {
            doSomething();
            log.info("处理完成");
        } catch (Exception e) {
            log.error("处理失败", e);
        }
    }
}
```

## ✅ 优势

| 特性 | System.out.println | @Slf4j |
|------|-------------------|---------|
| **性能** | 同步阻塞，性能差 | 异步，性能好 |
| **日志级别** | 不支持 | 支持（ERROR, WARN, INFO, DEBUG, TRACE） |
| **输出格式** | 简单 | 包含时间、线程、类名等信息 |
| **输出目标** | 仅控制台 | 控制台、文件、数据库等 |
| **配置灵活性** | 无 | 可通过配置文件灵活配置 |
| **异常堆栈** | 需要手动打印 | 自动打印完整堆栈 |
| **性能优化** | 无 | 支持参数化，延迟计算 |

## 🎯 最佳实践

### 1. 使用参数化日志

```java
// ❌ 不推荐：字符串拼接
log.info("用户 " + userId + " 执行了 " + action + " 操作");

// ✅ 推荐：使用占位符
log.info("用户 {} 执行了 {} 操作", userId, action);
```

### 2. 合理使用日志级别

```java
// ERROR：严重错误，需要立即处理
log.error("数据库连接失败", e);

// WARN：潜在问题，但不影响主流程
log.warn("配置项使用默认值: {}", key);

// INFO：重要的业务流程
log.info("用户登录成功: userId={}", userId);

// DEBUG：调试信息
log.debug("处理请求参数: {}", request);

// TRACE：非常详细的调试信息
log.trace("方法调用: method={}", method);
```

### 3. 避免在循环中打印日志

```java
// ❌ 不推荐：循环中打印
for (User user : users) {
    log.info("处理用户: {}", user.getId());
}

// ✅ 推荐：汇总打印
log.info("开始处理 {} 个用户", users.size());
for (User user : users) {
    processUser(user);
}
log.info("用户处理完成");
```

## 🔍 故障排查

### 问题 1：看不到日志

**原因**：日志级别设置过高

**解决**：
```properties
# 将日志级别降低到 DEBUG
logging.level.dev.langchain4j.example=DEBUG
```

### 问题 2：IDEA 提示找不到 log 对象

**原因**：Lombok 插件未安装或注解处理未启用

**解决**：按照上面的 IDEA 配置步骤进行配置

### 问题 3：编译时找不到符号 Slf4j

**原因**：Maven 依赖未下载或 IDE 缓存问题

**解决**：
```bash
# 清理并重新编译
mvn clean compile

# 或在 IDEA 中：Maven → Reload Project
```

## 📖 更多资源

- [Lombok 官方文档](https://projectlombok.org/features/log)
- [SLF4J 官方文档](http://www.slf4j.org/manual.html)
- [Spring Boot 日志配置](https://docs.spring.io/spring-boot/docs/current/reference/html/features.html#features.logging)
