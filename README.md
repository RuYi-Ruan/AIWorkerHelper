# AIWorkerHelper

AIWorkerHelper 是一个前后端分离的 AI 办公协作系统，目前在同一工作目录下包含两个项目：

- `AIWorkHelper-Java`：后端服务
- `aiworkhelper-web`：前端应用

系统覆盖用户管理、待办协作、审批流、部门与群组管理、实时聊天、文件上传，以及基于 DashScope 和 Spring AI 的智能助手能力。

## 目录结构

```text
AIWorkerHelper/
├─ AIWorkHelper-Java/     # Spring Boot 后端
└─ aiworkhelper-web/      # Vue 3 前端
```

## 项目概览

### 后端项目：AIWorkHelper-Java

后端基于 Spring Boot 构建，负责业务 API、权限认证、WebSocket、AI 工具调用、知识库和文件处理。

#### 技术栈

- Java 21 目标版本
- Spring Boot 3.2
- Spring Security + JWT
- Spring WebSocket
- MongoDB
- Redis Stack / RediSearch
- Spring AI Alibaba DashScope
- Maven

#### 主要能力

- 用户登录与用户管理
- 待办事项创建、分配、完成与记录
- 请假、补卡、外出等审批流程
- 部门与群组管理
- 私聊与群聊 WebSocket 通信
- AI 助手与 Tool Calling
- PDF 入库与知识库检索
- 文件上传

#### 后端核心模块

- `controller`：REST API 接口
- `service`：业务逻辑层
- `repository`：MongoDB 数据访问层
- `security`：JWT 与安全链路
- `websocket`：握手鉴权与聊天消息处理
- `ai/agent`：AI 调度入口
- `ai/tools`：待办、审批、聊天、知识库、文件、时间解析等工具
- `ai/knowledge`：PDF 处理与 Redis 向量检索

#### 运行依赖

- MongoDB：`127.0.0.1:27017`
- Redis Stack：`127.0.0.1:6379`
- DashScope API Key

#### 启动方式

在 `AIWorkHelper-Java` 目录下执行：

```powershell
mvn spring-boot:run
```

默认服务地址：

- HTTP API：`http://localhost:8888`
- WebSocket：`ws://localhost:9000/ws`

### 前端项目：aiworkhelper-web

前端基于 Vue 3 + TypeScript + Vite，负责业务页面、状态管理、接口调用以及 WebSocket 实时通信。

#### 技术栈

- Vue 3
- TypeScript
- Vite
- Element Plus
- Pinia
- Vue Router
- Axios
- 原生 WebSocket API

#### 主要能力

- JWT 登录态管理
- 工作台与业务导航
- 待办管理
- 审批创建与处理
- 部门与用户管理
- 知识库页面
- AI 聊天页面
- WebSocket 实时聊天
- 文件上传联调

#### 前端核心模块

- `src/api`：后端接口封装
- `src/views`：登录、工作台、待办、审批、部门、用户、聊天、知识库页面
- `src/router`：路由定义与登录守卫
- `src/stores`：Pinia 状态管理
- `src/utils/request.ts`：Axios 请求封装
- `src/utils/websocket.ts`：WebSocket 客户端、心跳与重连

#### 环境变量

开发环境默认配置：

- `VITE_API_BASE_URL=http://127.0.0.1:8888`
- `VITE_WS_BASE_URL=ws://127.0.0.1:9000`

#### 启动方式

在 `aiworkhelper-web` 目录下执行：

```powershell
npm install
npm run dev
```

默认开发地址：

- 前端页面：`http://localhost:3000`

## 本地联调流程

1. 启动 Redis Stack。
2. 启动 MongoDB。
3. 配置后端 `application.yml` 或外部环境变量。
4. 启动后端服务。
5. 启动前端开发服务。
6. 打开 `http://localhost:3000` 进行联调。

## 当前仓库说明

本目录准备整理为一个统一的 monorepo，用于同时管理前后端代码。

需要注意：

- 后端当前 `application.yml` 中仍包含本地开发配置，发布前应改为环境变量或外部配置。
- 两个子项目原本各自是独立 Git 仓库，若要作为父目录统一上传 GitHub，需要移除子目录内的 `.git` 并由父目录作为唯一仓库。

## 推荐后续步骤

1. 清理两个子项目中的历史 Git 元数据。
2. 在父目录初始化新的 Git 仓库。
3. 提交根目录 `README.md` 与 `.gitignore`。
4. 创建新的 GitHub 仓库并推送整个父目录。
