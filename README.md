# AI Code Helper

一个基于 Spring Boot、Vue 3 和 LangChain4j 的 AI 编程助手项目，支持流式对话、多轮记忆、RAG 知识检索和 MCP 工具调用，可用于代码问答、知识库检索和开发辅助场景。

## 项目特点

- 面向开发场景，支持代码问答、知识检索和连续追问
- 后端集成大模型、RAG、会话记忆和 MCP 工具能力
- 前端提供接近聊天产品的交互体验，支持流式渲染和 Markdown 展示
- 支持上传本地知识文件，补充项目文档、技术笔记和业务资料
- 具备输入安全护栏，适合作为 AI 应用实践项目继续扩展

## 功能特性

- AI 流式对话
- MongoDB 会话记忆
- Elasticsearch 混合检索 RAG
- 本地知识文件上传与入库
- MCP Web Search 工具接入
- Markdown 消息渲染
- 明暗主题切换
- 多轮上下文隔离

## 技术栈

### 后端

- Java 17
- Spring Boot 3.5.0
- LangChain4j
- DashScope
- MongoDB
- Elasticsearch

### 前端

- Vue 3
- Vite
- Axios
- Marked
- Highlight.js

## 项目结构

```text
ai-code-helper/
├─ src/main/java/com/example/aicoderhelper/
│  ├─ ai/                # AI 服务、RAG、MCP、会话记忆
│  ├─ controller/        # 对话与知识上传接口
│  ├─ config/            # 基础配置
│  └─ pojo/              # 数据对象
├─ src/main/resources/
│  ├─ application.yml
│  ├─ system-prompt.txt
│  └─ docs/
├─ src/test/java/
├─ ai-code-helper-frontend/
│  ├─ src/api/
│  ├─ src/components/
│  └─ src/utils/
└─ pom.xml
```

## 核心模块

- 对话服务：基于 LangChain4j 组织模型调用，支持流式返回
- 会话记忆：使用 MongoDB 持久化聊天记录，通过 `memoryId` 隔离上下文
- RAG 检索：结合向量检索和关键词检索，为问答提供知识增强
- MCP 工具：接入 Web Search，补充模型外部检索能力
- 前端界面：负责消息展示、文件上传、主题切换和交互状态管理

## 快速开始

### 环境要求

- JDK 17
- Maven 3.9+
- Node.js 18+
- MongoDB
- Elasticsearch

### 启动后端

```bash
mvn clean compile
mvn spring-boot:run
```

默认地址：`http://localhost:8081/api`

### 启动前端

```bash
cd ai-code-helper-frontend
npm install
npm run dev
```

默认地址：`http://localhost:3000`

## 配置说明

主要配置文件：`src/main/resources/application.yml`

当前项目涉及的关键配置包括：

- DashScope API Key
- MongoDB 连接地址
- MCP Web Search API Key

如果要正常使用知识检索能力，还需要确保 Elasticsearch 可访问。

## 注意事项

- 前端接口地址当前写死为 `http://localhost:8081/api`
- Elasticsearch 地址当前仍在 Java 配置类中定义
- 发布前建议将所有明文密钥迁移到环境变量或私有配置中
