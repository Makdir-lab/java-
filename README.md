# 账户模块智能客服示例（Java + LangChain4j + RAG + Spring Boot）

一个最小可运行的示例：用 LangChain4j 将「账户业务知识库」构建为向量检索（RAG），
让大模型基于知识库内容回答账户问题，并可调用账户查询 / 工单工具；
以 Spring Boot REST API 对外提供服务，同时保留 CLI 离线演示模式。

> 知识库内容与账户数据均为虚构的演示数据。

## 技术栈

- Java 17、Maven、Spring Boot 3.5.16
- LangChain4j 1.18.1（BOM 统一版本）
- 向量化：BGE-small-zh-v1.5 本地嵌入模型（进程内 ONNX 运行，无需 API Key，首次构建会下载约 95MB 模型依赖）
- 向量库：`InMemoryEmbeddingStore`（示例用；生产可替换为 Milvus / PgVector / Elasticsearch 等）
- 大模型：任意 OpenAI 兼容接口（OpenAI、阿里云百炼 DashScope、DeepSeek、本地 Ollama 等）

## RAG 数据流

```
知识库 Markdown → 文档切分(400字/重叠80) → 本地嵌入 → 内存向量库
用户提问 → 向量化 → Top-4 相似片段(阈值0.55) → 注入提示词 → LLM(可调用工具) → 回答
```

关键类（按包分层：`ai` 为 AI 核心能力，`config` 装配，`web` 对外接口，`cli` 命令行演示，`exception` 业务异常）：

| 文件 | 职责 |
| --- | --- |
| `AccountCsApplication` | Spring Boot 启动类 |
| `ai/AccountRag` | 知识库加载、切分、向量化入库、构建检索器 |
| `ai/AccountAssistant` | AiServices 接口：系统提示词 + RAG + 工具 + `@MemoryId` 会话记忆 |
| `ai/AccountTools` | 工具函数：账户信息查询、创建人工工单（演示数据） |
| `ai/AssistantFactory` | 对话模型与助手构建工厂（Spring 与 CLI 共用） |
| `config/RagConfig` | Bean 装配：检索器、工具、AiServices（含多会话记忆） |
| `config/LlmProperties` | 大模型配置绑定（`llm.*`，支持环境变量覆盖） |
| `web/AccountApiController` | REST 接口：`/api/chat`、`/api/knowledge/search` |
| `web/ApiExceptionHandler` | 统一错误响应（400/500/502/503） |
| `web/dto/*` | 请求 / 响应 DTO：`ChatRequest`、`ChatResponse`、`KnowledgeHit` |
| `exception/*` | 业务异常：`LlmNotConfiguredException`（503）、`AssistantInvocationException`（502） |
| `cli/AccountCsDemo` | CLI 入口：离线检索演示 / 交互式对话 |

## 目录结构

```
account-cs-rag-demo/
├── pom.xml
└── src
    ├── main
    │   ├── java/com/example/accountcs
    │   │   ├── AccountCsApplication.java        # 启动类
    │   │   ├── ai                               # AI 核心能力层
    │   │   │   ├── AccountAssistant.java        # AiServices 接口（系统提示词 / 记忆）
    │   │   │   ├── AccountRag.java              # 知识库加载与检索器构建
    │   │   │   ├── AccountTools.java            # 大模型可调用工具
    │   │   │   └── AssistantFactory.java        # 模型与助手构建工厂
    │   │   ├── cli                              # 命令行演示
    │   │   │   └── AccountCsDemo.java
    │   │   ├── config                           # Spring 装配与配置绑定
    │   │   │   ├── LlmProperties.java
    │   │   │   └── RagConfig.java
    │   │   ├── exception                        # 业务异常
    │   │   │   ├── AssistantInvocationException.java
    │   │   │   └── LlmNotConfiguredException.java
    │   │   └── web                              # REST 接口
    │   │       ├── AccountApiController.java
    │   │       ├── ApiExceptionHandler.java
    │   │       └── dto
    │   │           ├── ChatRequest.java
    │   │           ├── ChatResponse.java
    │   │           └── KnowledgeHit.java
    │   └── resources
    │       ├── application.yml
    │       ├── logback.xml
    │       └── knowledge
    │           ├── faq-login.md
    │           ├── account-lifecycle.md
    │           └── security.md
    └── test/java/com/example/accountcs
        └── ai
            └── AccountRagTest.java
```

## 运行

要求：JDK 17+、Maven 3.9+。

### 1）启动 REST API

```bash
# 可选：配置大模型（不配置也能启动，但 /api/chat 会返回 503）
export LLM_API_KEY=sk-xxx
export LLM_BASE_URL=https://api.openai.com/v1   # 可选，默认值
export LLM_MODEL=gpt-4o-mini                    # 可选，默认值

mvn spring-boot:run
```

服务默认监听 `http://localhost:8080`。

常见服务配置：

| 服务 | LLM_BASE_URL | LLM_MODEL |
| --- | --- | --- |
| OpenAI | https://api.openai.com/v1 | gpt-4o-mini |
| 阿里云百炼 DashScope | https://dashscope.aliyuncs.com/compatible-mode/v1 | qwen-plus |
| DeepSeek | https://api.deepseek.com/v1 | deepseek-chat |
| 本地 Ollama | http://localhost:11434/v1 | qwen2.5:7b |

### 2）REST 接口

**POST `/api/chat`** — 智能客服对话（RAG + 工具 + 按会话记忆）

```json
// 请求（sessionId 可省略，省略时自动生成）
{"sessionId": "user-42", "message": "账户被冻结了如何解冻？"}

// 响应
{"sessionId": "user-42", "reply": "请在「账户状态」页查看冻结原因……"}
```

```bash
curl -X POST http://localhost:8080/api/chat \
  -H "Content-Type: application/json" \
  -d '{"sessionId":"user-42","message":"Forget password"}'
```

> Windows 下部分终端（如 Git Bash 调用 curl.exe）对命令行内联中文存在编码问题，
> 建议用 UTF-8 文件提交：`curl --data-binary @request.json ...`，或改用 PowerShell 的 `Invoke-RestMethod`。

**GET `/api/knowledge/search?q=关键词&topK=4`** — 知识库向量检索（调试用，不调用大模型，无需 Key）

```bash
curl -G "http://localhost:8080/api/knowledge/search" \
  --data-urlencode "q=忘记登录密码" \
  --data-urlencode "topK=2"
```

```json
[{"source": "knowledge/faq-login.md", "score": 0.89, "text": "# 登录与密码问题 FAQ ……"}]
```

错误响应约定：

| 场景 | HTTP 状态码 | 响应体 |
| --- | --- | --- |
| 未配置 LLM_API_KEY | 503 | `{"error": "服务端未配置 LLM_API_KEY……"}` |
| 参数为空 / JSON 格式错误 | 400 | `{"error": "……"}` |
| 大模型调用失败 | 502 | `{"error": "调用大模型失败：……"}` |
| 其他未预期异常 | 500 | `{"error": "服务端内部错误，请稍后重试"}` |

### 3）CLI 离线检索演示（无需大模型 Key）

```bash
mvn compile exec:java -Dexec.args="--retrieve"
```

### 4）运行测试

```bash
mvn test
```

`AccountRagTest` 验证「忘记登录密码」问题能检索到密码重置相关片段（纯本地运行，无需联网与 Key）。

## 示例对话

```
用户：忘记登录密码了怎么办？
客服：您可以按以下步骤重置登录密码：1. 在登录页点击「忘记密码」……

用户：帮我查一下账号 A1001 的状态
客服：（调用 getAccountSummary 工具）账号 A1001：姓名 张*华，状态 正常……

用户：帮我创建一个工单，账号 A1002，解冻失败
客服：（调用 createServiceTicket 工具）已创建人工工单，工单号 T5001……
```

## 扩展知识库

1. 将新的 Markdown 文件放入 `src/main/resources/knowledge/`；
2. 在 `AccountRag.KNOWLEDGE_FILES` 中登记文件路径（显式清单便于控制上线内容）；
3. 重新运行即可，切分、向量化、入库自动完成。

## 生产化注意事项

- 向量库持久化与增量更新（Milvus / PgVector / Elasticsearch 等），避免每次全量重建
- 会话记忆当前为进程内存实现，多实例部署需替换为带 `ChatMemoryStore` 的持久化存储
- 文档级权限控制与敏感数据脱敏，工具返回数据必须按最小必要原则裁剪
- 检索质量评估（召回率、`minScore` 与 `maxResults` 调优），必要时引入重排序
- 提示注入防护与内容安全审核；系统提示词与知识库分离管理
- 审计日志与合规留痕
