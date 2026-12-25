# UniLink — 基于智能匹配的大学生校园活动与团队协作平台

> 依据《UniLink_软件需求规格说明书_V1.0》开发的 MVP 实现。
> 技术栈：**React 18 + TypeScript + Ant Design（前端） / Java 17 + Spring Boot 3（后端） / MySQL（数据库）**

## 一、快速启动

### 前置环境

| 工具 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 17+ | 运行后端 |
| Maven | 3.8+ | 构建后端（或使用已打好的 jar） |
| Node.js | 18+ | 运行前端 |
| MySQL | 8.0+ | 后端数据库（需提前启动服务） |

### 1. 启动后端（MySQL 数据库）

默认连接 `localhost:3306`，数据库名 `unilink`（不存在时自动创建），用户名 `root`、密码 `123456`。
连接信息可通过环境变量 `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` 覆盖，或直接修改
`backend/src/main/resources/application.yml`。

```bash
cd backend
mvn spring-boot:run
# 或者直接运行已打包好的 jar：
# java -jar target/unilink-backend-1.0.0.jar
```

- 后端地址：http://localhost:8080
- **首次启动自动建表并初始化模拟测试数据**（昵称带「测试·」前缀，明确标注为测试数据，不代表真实校园统计）

### 2. 启动前端

```bash
cd frontend
npm install
npm run dev
```

- 前端地址：http://localhost:5173

### 3. 登录测试账号（密码统一为 `123456`）

| 账号 | 角色 | 用途 |
| --- | --- | --- |
| `admin` | 管理员 | 后台管理：用户 / 活动 / 招募审核，平台统计 |
| `org1`、`org2` | 活动组织者 | 发布活动、审核报名、查看活动统计 |
| `stu1` ~ `stu6` | 学生 | 浏览报名活动、创建团队、发布招募、申请加入、查看匹配推荐 |

### 4. 一分钟体验主线流程

1. 用 `stu1` 登录 → 「团队广场」→「代码星球队」详情 → **查看匹配推荐**（核心特色：规则匹配 + 推荐原因）；
2. 用 `stu5` 登录 → 「团队广场」→ 对「代码星球队」申请加入 → 回 `stu1` 在团队详情审批；
3. 用 `stu2` 登录 → 活动广场 → 报名「Python 数据分析训练营」→ 用 `org1` 在活动详情审核通过 → `stu2` 查看报名状态；
4. 用 `admin` 登录 → 后台管理查看平台统计。

## 二、MySQL 配置说明

1. 启动 MySQL 服务（默认连接 `localhost:3306`）；
2. 默认用户名 `root`、密码 `123456`，数据库 `unilink` 会按需自动创建；如需修改，编辑
   `backend/src/main/resources/application.yml`，或使用环境变量覆盖：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的密码"
$env:DB_URL = "jdbc:mysql://localhost:3306/unilink?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&createDatabaseIfNotExist=true"
```

3. 如希望手动建库，可执行：`CREATE DATABASE unilink DEFAULT CHARACTER SET utf8mb4;`

## 三、后端冒烟测试

后端启动后，运行 `backend/smoke.sh`（Git Bash），覆盖需求书验收标准的核心链路：
注册/登录、重复账号拦截、活动搜索、报名与重复报名拦截、组织者审核、权限控制、
活动报名统计、团队申请审批、智能匹配、AI 接口权限控制。

## 四、目录结构

```
UniLink/
├── backend/                  # Spring Boot 后端
│   ├── pom.xml
│   ├── smoke.sh              # 接口冒烟测试脚本
│   └── src/main/java/com/unilink/
│       ├── auth/             # JWT 登录注册
│       ├── user/             # 用户与技能档案
│       ├── activity/         # 活动管理
│       ├── registration/     # 活动报名与审核
│       ├── team/             # 团队与成员
│       ├── recruitment/      # 招募需求
│       ├── joinapp/          # 加入团队申请
│       ├── match/            # 智能成员匹配（规则引擎）
│       ├── ai/               # 可选 AI 活动简介生成
│       ├── admin/             # 后台管理
│       ├── seed/             # 测试数据初始化
│       ├── config/           # 安全配置（JWT + RBAC）
│       └── common/           # 统一响应 / 异常 / 工具
├── frontend/                 # React + TS + AntD 前端
│   └── src/pages/            # 登录注册 / 活动广场 / 团队广场 / 后台等页面
├── docs/
│   └── ARCHITECTURE.md       # 架构说明（本次交付）
└── README.md
```

## 五、AI 能力（可选）

活动创建 / 编辑表单支持可选 AI 简介生成与润色。AI 只根据活动信息生成文案，
内容会回填到可编辑的简介框中，不会自动保存；候选人筛选和权限校验仍由后端规则处理。
默认使用 DeepSeek OpenAI 兼容接口：

```yaml
app:
  ai:
    enabled: true
    api-url: https://api.deepseek.com/chat/completions
    api-key: ${AI_API_KEY:}
    model: deepseek-chat
```

在 PowerShell 启动后端前设置密钥，并在同一个窗口运行服务：

```powershell
$env:AI_API_KEY = "你的 DeepSeek API Key"
cd backend
mvn spring-boot:run
```

不要将 API Key 写入配置文件或提交到代码仓库。未配置密钥时，AI 简介生成不可用，
但可以继续手动填写活动简介，其他功能不受影响。
