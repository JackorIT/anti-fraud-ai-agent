# 反诈 AI 超级智能体平台前端

这是一个基于 Vue3 开发的反诈 AI 应用平台，包含两个核心应用：反诈 AI 知识顾问和反诈 AI 超级智能体。

## 功能特点

- 🛡️ **反诈 AI 知识顾问**：多轮对话 + RAG 反诈知识库，识别诈骗类型并提供防骗建议
- 🤖 **反诈 AI 超级智能体**：基于 ReAct 自主规划，支持联网搜索、工具调用并生成完整处置方案

## 技术栈

- Vue3
- Vue Router
- Axios
- SSE (Server-Sent Events)

## 开发说明

### 环境要求

- Node.js >= 16.0.0
- npm >= 7.0.0

### 安装依赖

```bash
npm install
```

### 启动开发服务器

```bash
npm run dev
```

### 构建项目

```bash
npm run build
```

## 后端接口

项目依赖以下后端接口（后端 context-path 为 `/api`）：

- `/api/ai/anti_fraud/chat/sse` - 反诈 AI 知识顾问对话接口
- `/api/ai/anti_fraud/chat/rag/sse` - 反诈 AI 知识顾问知识库问答接口
- `/api/ai/anti_fraud/manus/chat` - 反诈 AI 超级智能体接口

后端服务默认运行在 `http://localhost:8123`

## Docker 部署

```bash
# 构建镜像（前端目录下执行）
docker build -t anti-fraud-ai-agent-frontend .

# 与后端容器在同一 Docker 网络中运行，nginx 会把 /api 请求转发到容器 anti-fraud-ai-agent-backend
docker run -d --name anti-fraud-ai-agent-frontend --network anti-fraud-ai-agent-network -p 3000:80 anti-fraud-ai-agent-frontend
```

访问 `http://localhost:3000`
