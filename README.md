# Image Vault Backend

Image Vault 是一个面向个人图库和团队素材空间的图片资产管理后端，支持图片上传、对象存储、空间协作、权限控制、图片审核、颜色检索、批量编辑和基础数据分析。

这个仓库整理成了适合公开展示的学习实践版本：敏感配置全部改为环境变量，接口测试中的登录态已清理，并补充了请求追踪、健康检查和 GitHub 发布说明，便于面试时讲清楚系统设计与工程化取舍。

## 技术栈

- Java 17
- Spring Boot 2.7.6
- MyBatis-Plus
- MySQL
- Redis + Spring Session
- Sa-Token
- Tencent COS SDK
- Knife4j
- Hutool
- Caffeine
- WebSocket + Disruptor

## 核心能力

- 用户注册、登录、角色权限与管理员后台能力
- 图片上传、编辑、删除、审核、标签分类和分页检索
- 私有空间、团队空间、成员角色和空间级权限控制
- 图片主色提取、按颜色相似度搜索
- 图片扩图任务接入，密钥通过环境变量注入
- WebSocket 协同编辑消息处理
- 空间容量、分类、标签、用户行为等统计分析
- 请求级 `X-Request-Id` 追踪，便于日志排查和链路定位

## 目录结构

```text
image-vault-backend
├── httpTest/                  # HTTP Client 调试用例，已移除真实 cookie
├── sql/                       # 数据库初始化脚本
├── src/main/java/com/imagevault/backend
│   ├── api/                   # 第三方接口封装
│   ├── common/                # 通用响应、分页、删除请求
│   ├── config/                # Web、JSON、COS、请求追踪等配置
│   ├── controller/            # REST API
│   ├── manager/               # 文件、对象存储、鉴权、分片、WebSocket 管理
│   ├── mapper/                # MyBatis Mapper
│   ├── model/                 # DTO、Entity、Enum、VO
│   ├── service/               # 业务接口与实现
│   └── utils/                 # 颜色处理工具
├── src/main/resources/
│   ├── application.yml        # 安全默认配置
│   ├── application-local.example.yml  # 本地配置模板
│   └── application-prod.example.yml   # 生产配置模板
├── .env.example               # 环境变量示例
└── pom.xml
```

## 快速启动

1. 准备依赖

```bash
java -version
mvn -version
```

需要 JDK 17、Maven 3.6+、MySQL、Redis。

2. 初始化数据库

```bash
mysql -u root -p < sql/create_table.sql
```

默认数据库名为 `image_vault`。

3. 配置环境变量

复制 `.env.example` 的键值到你的本地环境或 IDE 启动配置中，至少需要配置：

```bash
DB_URL=jdbc:mysql://localhost:3306/image_vault?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
DB_USERNAME=root
DB_PASSWORD=your_password
REDIS_HOST=127.0.0.1
COS_SECRET_ID=your_secret_id
COS_SECRET_KEY=your_secret_key
ALIYUN_AI_API_KEY=your_api_key
```

4. 启动服务

```bash
mvn spring-boot:run
```

5. 访问接口文档和健康检查

```text
http://localhost:8123/api/doc.html
http://localhost:8123/api/health
```

## 安全说明

- 仓库不保存真实数据库密码、Redis 密码、COS 密钥、AI API Key 或登录 cookie。
- `application.yml` 只保留环境变量占位和安全默认值。
- `application-local.yml`、`application-prod.yml`、`.env` 已加入 `.gitignore`，公开仓库只保留 `.example` 模板。
- 如果任何密钥曾经出现在压缩包或旧仓库历史中，请到对应云平台立即轮换。

## 面试可讲的改造点

- 将硬编码配置改造成环境变量驱动，区分本地和生产配置，降低泄密风险。
- 重命名 Maven 坐标、包名、数据库名和 API 文档信息，让项目成为独立的个人实践工程。
- 增加 `RequestIdFilter`，统一生成或透传 `X-Request-Id`，便于线上问题定位。
- 健康检查接口返回结构化状态，适合后续接入容器探活或部署平台。
- 清理旧 Git 历史、编译产物和 IDE 文件，只保留可公开上传的源码与文档。

## GitHub 上传建议

```bash
git init
git add .
git commit -m "init image vault backend"
git branch -M main
git remote add origin <your-github-repo-url>
git push -u origin main
```

上传前建议再执行一次：

```bash
git status
git diff --cached
```
