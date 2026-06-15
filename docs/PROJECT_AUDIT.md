# Edge English Tutor 项目审计

## 当前项目模块结构

- 根目录保留上游 `README.md`、`DEVELOPMENT.md`、`LICENSE`、`model_allowlist.json`、`model_allowlists/`、`skills/` 和 `mcp/`。
- Android 工程位于 `Android/src`，主应用模块为 `Android/src/app`。
- Android 源码主包仍为 `com.google.ai.edge.gallery`，以降低二次开发对上游推理、下载、Hilt、DataStore、WorkManager 和 Proto 代码的破坏面；发布包名通过 `applicationId = "com.edgeenglish.tutor"` 改造。
- Compose UI 主要位于 `Android/src/app/src/main/java/com/google/ai/edge/gallery/ui`。

## 模型管理相关代码位置

- 模型白名单解析：`data/ModelAllowlist.kt`
- 模型数据结构：`data/Model.kt`
- 模型下载仓库：`data/DownloadRepository.kt`
- 下载 Worker：`worker/DownloadWorker.kt`
- 模型中心 UI：`ui/modelmanager/GlobalModelManager.kt`、`ModelManager.kt`、`ModelList.kt`
- 模型初始化状态：`ui/modelmanager/ModelManagerViewModel.kt`

## 推理相关代码位置

- 推理抽象：`runtime/LlmModelHelper.kt`
- LiteRT-LM 辅助：`ui/llmchat/LlmChatModelHelper.kt`
- AICore 辅助：`runtime/aicore/AICoreModelHelper.kt`
- 通用运行时入口：`runtime/runtimeHelper`
- Chat 推理流：`ui/llmchat/LlmChatViewModel.kt`
- Prompt Lab 单轮推理：`ui/llmsingleturn/LlmSingleTurnViewModel.kt`

## Chat / Prompt Lab / Ask Image / Audio Scribe / Agent Skills

- AI Chat：`ui/llmchat/LlmChatTaskModule.kt`、`LlmChatScreen.kt`
- Ask Image：`ui/llmchat/LlmAskImageScreen` 与 `LlmAskImageTask`
- Ask Audio / Audio Scribe 基础能力：`ui/llmchat/LlmAskAudioScreen`、`ui/common/chat/AudioRecorderPanel.kt`
- Prompt Lab：`ui/llmsingleturn/*`
- Agent Skills：`customtasks/agentchat/*`、`assets/skills/*`、`SkillsSerializer.kt`

## 可以复用的模块

- 模型白名单、Hugging Face 下载、断点状态、删除和导入模型。
- 本地模型初始化、配置、推理和流式输出。
- Chat 消息组件、Markdown 渲染、模型选择器、模型状态提示。
- Open Source Licenses 插件和 Apache-2.0 License。

## 本次新增模块

- `english/data/db`：Room 表、DAO、Database。
- `english/data/repository`：学习历史、单词、统计和默认模型 Repository。
- `english/domain`：英语学习任务 ID、模式枚举、场景枚举。
- `english/prompts`：集中 Prompt 模板。
- `english/domain/usecase`：统一端侧英语 AI 调用接口与实现。
- `english/ui/common`：英语学习单轮练习 UI 和 ViewModel。
- `english/ui/tasks`：英语学习 CustomTask 注册。
- `ui/home/HomeScreen.kt`：英语学习 Dashboard、练习入口、单词本搜索/复习/导出、轻量模型中心、学习历史与开源许可入口。
