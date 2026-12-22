# 反诈 AI 超级智能体（anti-fraud-ai-agent）

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4-6DB33F) ![Spring AI](https://img.shields.io/badge/Spring%20AI-1.0-6DB33F) ![Vue](https://img.shields.io/badge/Vue-3-42b883) ![Docker](https://img.shields.io/badge/Docker-Compose-2496ED)

**在线体验：http://8.148.85.202:8080**

面向电信网络诈骗识别与防范场景的 AI 智能体应用，基于 Spring Boot 3 + Spring AI + DeepSeek 构建。项目包含两种形态：

- **反诈 AI 知识顾问**：多轮对话 + RAG 知识库问答 + 结构化风险评估报告
- **ReAct 超级智能体**：自主推理并调用工具（联网搜索、网页抓取、PDF 生成）完成任务


## 界面预览

**主页**
![index.png](src/main/resources/photo/index.png)
**反诈AI知识顾问**
![advisor.png](src/main/resources/photo/advisor.png)
**反诈AI超级智能体**
![manus.png](src/main/resources/photo/manus.png)


## 整体架构

```mermaid
flowchart LR
    U[用户浏览器 Vue3] -->|HTTP / SSE| N[Nginx]
    N -->|/api 反向代理| B[Spring Boot 后端]
    B --> C[ChatClient / Advisor 链]
    C --> L[DeepSeek 大模型]
    C --> M[多轮对话记忆]
    C --> R[RAG 检索增强]
    R --> V[(PGvector 向量库)]
    B --> A[ReAct 超级智能体]
    A --> T[工具调用]
    T --> W[联网搜索 / 网页抓取 / PDF 生成]
    B -.Stdio / SSE.-> P[图片搜索 MCP Server]
```

## 技术栈

| 层次 | 技术 |
|---|---|
| 基础框架 | Java 21、Spring Boot 3.4、Spring AI 1.0 |
| 大模型 | DeepSeek（chat + Search API），支持切换通义千问、Ollama 本地模型 |
| 向量数据库 | PGvector（HNSW 索引 + 余弦距离） |
| 智能体 | 自研 ReAct 智能体框架（BaseAgent → ReActAgent → ToolCallAgent） |
| 工具库 | Kryo（记忆序列化）、Jsoup（网页抓取）、iText（PDF 生成）、Hutool、Knife4j |
| 前端 | Vue 3、Vite、Axios、Server-Sent Events |
| 部署 | Docker 多阶段构建、Docker Compose、Nginx 反向代理 |

## 核心实现

### 1. 多轮对话与记忆持久化

- 基于 `MessageWindowChatMemory`（滑动窗口 20 条）+ `MessageChatAdvisor` 实现多轮对话记忆
- 自实现基于 Kryo 序列化的文件持久化 `ChatMemoryRepository`（`FileBasedChatMemoryRepository`），每个会话保存为一个本地文件，服务重启后可按会话 ID 恢复上下文；会话 ID 经过文件名安全处理，防止路径穿越
- 通过统一的 `ChatModel` 抽象接入大模型，并提供 Mock 模型开关，无 API Key 也可启动演示

### 2. RAG 知识库问答

```mermaid
flowchart LR
    Q[用户口语化提问] --> RW[查询重写<br/>RewriteQueryTransformer]
    RW --> E[Embedding 向量化]
    E --> S[(PGvector<br/>HNSW + 余弦距离)]
    D[反诈 Markdown 文档] --> ETL[文档 ETL<br/>TokenTextSplitter 切分]
    ETL --> S
    S --> TG[TopK 检索]
    TG --> CTX[上下文增强<br/>QuestionAnswerAdvisor]
    CTX --> LLM[大模型生成回答]
```

- **文档 ETL**：`MarkdownDocumentReader` 读取知识文档，自定义 `TokenTextSplitter` 按分隔线切分、过滤代码块并标注来源元信息
- **查询重写**：`QueryRewriter` 将口语化提问改写为适合检索的关键词，缓解检索偏移
- **检索增强**：`QuestionAnswerAdvisor` 将检索结果注入 Prompt；向量库支持 PGvector 与内存向量库切换
- **向量模型**：通过 `app.embedding` 开关选择。`dashscope` 使用阿里云百炼的向量模型（需配置 `spring.ai.dashscope.api-key`）；默认为 `mock`，使用本地哈希向量兜底。向量模型不可用或维度与向量表不一致时自动回退为哈希向量，保证应用可以启动

### 3. 工具调用（Tool Calling）

基于 `@Tool` / `ToolParam` 实现 7 种工具，并关闭 Spring AI 内置的工具执行循环，通过 `ToolCallingManager` 自主维护助手消息与工具结果的上下文：

| 工具 | 说明 | 本地开发 | 生产环境 |
|---|---|---|---|---|
| `searchWeb` | 联网搜索（DeepSeek Search API） | 开启 | 开启 |
| `scrapeWebPage` | 网页抓取（Jsoup，带 SSRF 防护） | 开启 | 开启 |
| `generatePDF` | 生成 PDF 报告（iText） | 开启 | 开启 |
| `doTerminate` | 终止任务 | 开启 | 开启 |
| 文件读写 | 读写服务器文件 | 开启 | **关闭** |
| 终端操作 | 执行系统命令 | 开启 | **关闭** |
| 资源下载 | 下载外部文件到磁盘 | 开启 | **关闭** |

工具通过 `ToolRegistration` 按配置开关注册，启动时打印实际注册的工具列表，便于核对。

### 4. ReAct 超级智能体

```mermaid
stateDiagram-v2
    [*] --> IDLE
    IDLE --> RUNNING: 用户提问
    RUNNING --> RUNNING: think() 选择工具 → act() 执行工具
    RUNNING --> FINISHED: 模型不再调用工具 / 调用终止工具
    RUNNING --> FINISHED: 达到最大步骤数（兜底）
    RUNNING --> ERROR: 执行异常
    FINISHED --> [*]
    ERROR --> [*]
```

- 分层架构：`BaseAgent`（状态机 + 步骤循环 + SSE 推送）→ `ReActAgent`（think / act）→ `ToolCallAgent`（基于大模型的推理与工具执行）→ `AntiFraudManus`（反诈场景提示词）
- 通过状态机、最大步骤限制（20 步）与终止工具保障任务可控结束，防止无效循环
- 每一步的思考与工具结果通过 SSE 实时推送给前端

### 5. SSE 流式推送

- `SseEmitter` + `CompletableFuture` 异步执行智能体任务并逐步推送
- `Flux` + `ServerSentEvent` 封装流式数据，解决纯文本 SSE 换行符丢失问题
- Nginx 反向代理针对 SSE 关闭缓冲

### 6. MCP 服务

`image-search-mcp-server` 是独立模块，基于 Spring AI MCP 开发图片搜索 MCP Server，支持 Stdio / SSE 双传输模式，可被其他 AI 应用作为工具接入。

```bash
cd image-search-mcp-server
# 使用前在 image-search-mcp-server/src/main/resources/application.yml 的 pixabay.api-key 中填写 Key；公开仓库请改用环境变量 PIXABAY_API_KEY
mvn spring-boot:run -Dspring-boot.run.profiles=stdio   # Stdio 模式
mvn spring-boot:run -Dspring-boot.run.profiles=sse     # SSE 模式
```

## 生产环境安全加固

项目已在公网部署，针对开放环境做了以下处理：

| 风险 | 措施 |
|---|---|
| 提示词注入诱导执行命令 / 读写文件 | 高风险工具按环境开关，生产环境只保留 4 个安全工具 |
| SSRF（访问内网 / 云元数据地址） | `SafeUrlChecker` 校验目标地址并逐跳校验重定向，禁止访问内网、回环、云元数据网段 |
| 路径穿越 / 恶意文件名 | 统一文件名清洗，拒绝路径分隔符与相对路径 |
| 接口被刷（消耗大模型额度） | 单 IP 每分钟 10 次 + 全站每日 300 次限流，Nginx 层 `limit_req` 二次限流 |
| 接口文档泄露 | 关闭 Springdoc / Knife4j，并用过滤器对文档路径统一返回 404 |
| 容器逃逸 / 提权 | 多阶段构建、非 root 用户运行、`.dockerignore` 排除本地配置文件 |
| 密钥泄露 | 密钥只通过环境变量注入，`.env` 不进入镜像与代码仓库 |

## 部署架构

```mermaid
flowchart TB
    subgraph 服务器[阿里云轻量应用服务器]
        direction LR
        N[Nginx 容器<br/>:80 → 宿主机 :8080] -->|限流 + SSE 不缓冲| B[后端容器<br/>Java 21 · 非 root]
        B --> P[(PGvector 容器<br/>仅内部网络)]
    end
    B -->|HTTPS| DS[DeepSeek API]
    用户 -->|http://公网IP:8080| N
```

三容器由 Docker Compose 编排，均配置 `restart: unless-stopped`；针对 1GB 内存服务器做了 JVM 堆上限、容器内存限制与数据库参数调优。

## 本地运行

**后端**

1. 启动一个 PostgreSQL + PGvector 实例（端口 5432），连接信息在 `src/main/resources/application-local.yml` 中配置
2. 在 `src/main/resources/application-local.yml` 中填写 DeepSeek API Key
3. （可选）要使用真实的向量模型，在 `src/main/resources/application-local.yml` 中填写 `spring.ai.dashscope.api-key`，并把 `application.yml` 中的 `app.embedding` 改为 `dashscope`
4. 运行启动类 `com.zc.antifraud.AntiFraudAiAgentApplication`，服务地址 `http://localhost:8123/api`

对话记忆保存在 `tmp/chat-memory` 目录（已加入 `.gitignore`）。

**前端**

```bash
cd anti-fraud-ai-agent-frontend
npm install
npm run dev
```

访问 `http://localhost:5173`。

## 生产部署

```bash
# 1. 在项目根目录创建 .env（参考 .env.example）
cp .env.example .env
# 填写 DEEPSEEK_API_KEY 和 PGVECTOR_PASSWORD

# 2. 构建并启动
docker compose up -d --build

# 3. 查看日志
docker logs -f anti-fraud-ai-agent-backend-1
```

访问 `http://<服务器IP>:8080`。

> 注意：不要执行 `docker compose down -v`，`-v` 会删除数据卷。

## 目录结构

```
anti-fraud-ai-agent
├── src/main/java/com/zc/antifraud
│   ├── agent        # ReAct 智能体（BaseAgent / ReActAgent / ToolCallAgent / AntiFraudManus）
│   ├── advisor      # 自定义 Advisor（日志、重读校验）
│   ├── app          # AI 应用能力层（对话、RAG、结构化报告）
│   ├── chatmemory   # 基于 Kryo 的文件持久化记忆
│   ├── config       # 配置（限流、跨域、Mock 模型、文档拦截）
│   ├── controller   # 接口层
│   ├── rag          # 文档加载、切分、查询重写、向量库配置
│   └── tools        # 工具与注册
├── src/main/java/com/zc/imagesearchmcp   # 图片搜索 MCP Server
├── src/main/resources/document/anti-fraud   # 反诈知识库文档
├── anti-fraud-ai-agent-frontend             # Vue3 前端
├── image-search-mcp-server                  # MCP Server 模块
├── Dockerfile / docker-compose.yml         # 容器化部署
└── application-prod.yml                      # 生产环境配置
```

## 作者

章臣（[JackorIT](https://github.com/JackorIT)）—— Java 后端 / AI 应用开发
