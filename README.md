# 端侧英语教练 / Edge English Tutor

端侧英语教练是一款基于端侧大模型的 Android 英语学习 App。用户可以在手机上下载合适的本地模型，然后离线进行 AI 英语陪练、语法纠错、单词记忆、阅读理解、口语练习、听力精听和图片学英语。

本项目基于 Apache-2.0 开源项目 `google-ai-edge/gallery` 二次开发，保留上游 License、模型下载、模型管理、本地推理、Chat、Ask Image、Ask Audio、Prompt Lab、Agent Skills 等基础能力。产品品牌、首页、导航、学习 Domain 层和本地学习数据已改造为 Edge English Tutor，不代表 Google 官方应用。

## 核心功能

- 首页 Dashboard：今日学习目标、学习统计、推荐任务、当前模型状态。
- AI 英语教练：复用本地 LLM Chat，支持自由聊天、中文解释、全英文沉浸、老师、外教、面试官、商务英语和旅行英语模式。
- 语法纠错：输入英文句子或段落，输出修正、错误分析、自然表达和练习题。
- 单词记忆：添加单词，使用本地模型生成释义、例句、搭配、近义词和记忆提示。
- 阅读理解：粘贴英文文章，生成难度、摘要、生词表、长难句和阅读题。
- 口语陪练：用文本模拟口语回答，按场景给出改写、评分和追问。
- 听力精听：复用原音频 Chat 能力，支持音频输入能力模型；普通文本模型可粘贴英文转写。
- 图片学英语：复用原图片 Chat 能力，支持图片输入能力模型。
- 模型中心：复用模型下载、删除、导入、Benchmark 和 Hugging Face 授权能力。
- 单词本：支持本地搜索、收藏、复习状态、删除和 CSV 导出。
- 我的：学习统计、学习历史、历史收藏、本地数据说明、开源许可入口。

## 技术架构

- Kotlin + Jetpack Compose + Material 3
- ViewModel + StateFlow + Coroutine
- Hilt 依赖注入
- Room 保存学习历史、单词、口语记录和学习统计
- DataStore 继续保存上游设置、模型导入、聊天历史等数据
- LiteRT-LM / MediaPipe / AICore 相关能力沿用上游项目
- WorkManager 继续负责模型下载

新增英语学习模块位于：

```text
Android/src/app/src/main/java/com/google/ai/edge/gallery/english/
  data/db/
  data/repository/
  domain/
  domain/usecase/
  prompts/
  ui/common/
  ui/tasks/
```

审计记录见 [docs/PROJECT_AUDIT.md](docs/PROJECT_AUDIT.md)。

## 本地构建

Android 工程位于 `Android/src`。

```bash
cd Android/src
./gradlew clean
./gradlew assembleDebug
```

最低系统版本沿用上游项目：Android 12+。

## Hugging Face Developer Application 配置

模型下载功能需要配置自己的 Hugging Face OAuth 应用，不要提交个人 Token 或密钥。

1. 在 Hugging Face 创建 Developer Application。
2. 修改 `Android/src/app/src/main/java/com/google/ai/edge/gallery/common/ProjectConfig.kt`：
   - `clientId`
   - `redirectUri`
3. 修改 `Android/src/app/build.gradle.kts`：
   - `manifestPlaceholders["appAuthRedirectScheme"]`
4. Redirect URI 的 scheme 需要和 `appAuthRedirectScheme` 一致。

## 模型下载说明

模型列表来自上游 allowlist 和本地缓存。模型中心支持：

- 推荐模型展示
- 下载 / 删除
- 导入本地模型
- Hugging Face 授权下载 gated model
- Benchmark 入口
- 设置默认英语学习模型

普通学习功能在模型下载后可离线运行。

## 隐私说明

- 学习输入、AI 输出、单词本和统计默认保存在本机 Room 数据库。
- 本地推理不会把用户学习内容上传到服务器。
- 网络只用于模型下载、Hugging Face 授权和可选的模型列表更新。
- 本项目不硬编码 Hugging Face Token 或个人密钥。

## MVP 状态

已实现：

- 品牌名、applicationId、主题色和图标占位改造
- 英语学习 Dashboard 和底部导航
- 英语学习任务注册
- 复用模型下载、删除、导入、初始化与推理能力
- AI 英语教练 Chat
- 语法纠错
- 单词卡生成与本地保存
- 阅读理解
- 口语场景练习
- 听力音频/文本精听包装
- 图片学英语包装
- 学习历史、历史收藏、单词本、单词搜索、复习状态、CSV 导出、学习统计
- 开源许可入口

暂缓：

- 真正的发音打分
- 复杂 SRS 复习算法和复习提醒
- 云同步、账号、付费系统
- 完整课程体系

## Roadmap

### V1.1

- 口语录音转写和发音评分
- 听力材料导入体验精修
- 图片学英语结果结构化卡片
- 更多情景对话脚本
- 单词复习提醒

### V1.2

- SRS 记忆算法
- 雅思口语专项
- 商务英语专项
- 学习计划生成
- 每日自动任务

### V1.3

- 本地 RAG 知识库
- 用户导入教材
- 自定义 Prompt 模板
- 更完整的学习数据导出
- 多设备同步，可选

### V2.0

- iOS 版本
- macOS 版本
- 课程市场
- 本地模型推荐系统
- 付费高级功能

## 开源许可

本项目保留上游 Apache License, Version 2.0。详情见 [LICENSE](LICENSE)。
