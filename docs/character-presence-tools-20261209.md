# 角色感知独立工具、高级选项与后台通知

日期：2026-12-09。任务来源：维护者提供的“角色感知独立工具”任务包及高级选项、自主运行不弹悬浮窗两份补充。包内说明作为需求参考，执行范围服从维护者的当前授权与仓库约定。

## 基线与范围

- 改前 HEAD：`b2520e94594f8211410430c0eec0d8ed6318fab2`；初始工作树干净，index tree 为 `ca92d3914d88e8743a080c79fa75babc0626a012`。
- 实际源码基线为 `3.3.4-work.2 / 215`、DB34。本批保持；后续版本与构建仍由维护者的桌面菜单控制，不照任务包示例自行改版号。
- 仅改源码、JVM 测试、三语文案和说明。不构建 APK/AAB/ZIP，不运行 Play、Lint、设备测试或真实供应商请求，不提交/推送/tag/发布，不更改签名、依赖或个人构建菜单。

## 五个感知工具

普通角色轮且该角色开启感知时一次注册五个工具，均为 L0_READ。子功能关闭时工具仍存在，执行返回 `unavailable` 原因。沿用普通工具审批策略：Partial 下免审批，AskAll 仍询问，AllowAll 免审批。

| 工具 | 输入与结果 |
|---|---|
| `presence_now` | 无参数；保留现有聚合字段及类型：`foreground_app`、`media.app` 仍为字符串。自动截屏继续抽样，未采样不带 `vision`。 |
| `presence_notifications` | `limit` 默认 5，整数钳到 1～10；白名单通知按最近在前返回 `items`，应用包名/标签、标题 40 字符、正文 80 字符、相对分钟数；无原始时间戳。关闭为 `notification_disabled`，空白名单为 `items:[]` + `no_whitelist`。 |
| `presence_media` | 无参数；未播放为 `playing:false`；播放时返回应用对象、标题、作者。关闭为 `media_disabled`。 |
| `presence_screen` | 无参数；屏幕状态、可选前台应用对象、距上次会话分钟数。关闭前台检测则不返回前台字段；无 UsageStats 权限且无法读到前台时标注 `foreground_unavailable:permission`。 |
| `presence_screenshot` | `max_chars` 默认 500，整数钳到 200～800；返回 `text` + `truncated`。显式调用跳过抽样，仍受开关、白名单、亮屏解锁、截图日上限与无障碍/OCR条件限制。 |

整数 schema 提供默认值和上下限；小数、字符串、布尔值等非整数使用默认值，非对象参数返回 `invalid_arguments`。超出 Int 甚至 Long 范围的整数也按范围钳制。

`PresenceSenseReader` 管理共用读取流程，设备接口由运行时提供，测试可用替身覆盖真实门禁顺序。所有读取前先检查敏感应用，读取后再复核设置和敏感状态；命中敏感仅返回 `paused:sensitive_app`，执行中配置变化返回 `settings_changed`。文本统一经 `PresenceText.clean` 清理空白、过滤 6 位及以上连续数字并限长。

截图由同一个内存 Mutex 串行执行，等待后重新读取截图日计数。捕获后、向 OCR 发送前再检查配置、屏幕、前台包名和敏感门禁；图片保持内存数据 URL，不落盘、不经过 OCR 磁盘缓存。独立截图只在成功 OCR 后累计一次；原聚合/主动感知仍保持捕获时保守计数。取消向上传播，失败返回 `ocr_failed`；次数满、无白名单、无服务等分别返回具体原因。

## 普通轮与自主轮隔离

`ChatRequestFactory.createContext` 将 `presenceToolsEnabled` 透传工具工厂和本轮上下文；默认 true。`runCharacterPresenceTurn` 显式传 false，自主轮不注册这五项，也不追加“当下感知”引导。普通角色轮的引导在框架系统提示中追加，不写入角色人设或 `promptModules`；提醒先查询、不能编造、数据不写记忆/工作区，截图需用户明确要求。

工作/群组/脉搏请求中没有角色对象，不追加此段。原会话系统提示覆盖、记忆、工具提示层仍保留，未更改宏七文件、正则或生成循环。

## 高级选项与独立本地工具页

角色详情页顺序为：角色卡 / 基础 / 提示词 / 请求 / MCP / 扩展 / 高级选项。高级选项只有三个入口：角色记忆、实时感知、本地工具。旧保存的第八个 Tab 索引钳到最后一项，防止越界。

`Screen.CharacterLocalTools(id)` 与 `CharacterLocalToolsPage` 新增独立路由，直接复用 `AssistantLocalToolContent`。外部 Column 不滚动，内部原组件管理滚动与权限提示。保存沿用 `withAssistantEdit(base,target,latest)`，只合并此次编辑的差量，保留并发修改的感知/风格笔记等字段；取消传播，普通失败显示错误。原助手本地工具页面未改。

三语各新增 `character_advanced_options`、`character_local_tools_desc` 两条，总数由 2,940 增至 2,942。译文采用任务包给定值，使用现有 i18n CLI 的 add/set 路径生成；本机无 Bun，本批以 Node TypeScript 转换兼容执行 CLI，未修改工具源码、配置或依赖，未调用外部翻译服务。

## 自主轮悬浮窗与通知

- `getConversationJobsForFloating` 过滤临时角色轮，完整任务注册表仍包含该任务；结束后的下一次用户主动生成仍正常进入悬浮窗集合。`ChatFloatingTracker` 和脉搏过滤保持。
- 当前源码的自主轮原本由角色运行时自行通知，并不发普通完成事件。因此仅删除通知排除会缺少失败通知；保留旧通知再追加事件又可能重复。本批移除运行时直接发通知，改为用一次 `ChatGenerationEnded` 事件交给现有通知管理器，附仅内存使用的角色 ID，以便发送时复核当前角色设置和敏感门禁。
- Committed 且有文本：先结算，再异步发完成事件；`<silent>` 不发。NotCommitted：沿原 finally 同日回滚，发通用失败事件。Unknown：保留配额，不通知。运行时门禁未通过、尚未调用生成入口或取消退出不发失败事件。
- 自主通知须在后台、角色感知仍开启、通用完成通知开启且未命中敏感门禁时发送。取消/日志/通知异常不改提交判定；异步任务单独传播取消。自主轮不发 live update，也不清理其他会话持有的进度通知。普通用户完成/失败通知与脉搏原路径保持。
- 未改变 used/冷却的认领落盘、同日回滚、NonCancellable 持久化、数据库精确确认与 Unknown 策略；未引入 reserved、attempt 表或重启对账。

## 验证

证据目录：`artifacts/presence-tools-20261209-O9mSKW/`。最终命令与统计写入根 `DELIVERY.md`；首轮失败日志保留，不能当作最终成功证据。

回归覆盖工具注册隔离、schema/整数边界、审批、关闭子功能不读内容、全工具敏感门禁、白名单和保留期、媒体/屏幕字段、截图采样与显式绕过、日上限串行、OCR 失败/取消/复核、聚合 schema 兼容、框架提示层隔离、通知三态与前后台门禁、临时角色任务过滤和 DeepSeek 网页协议。

静态证据 `static-verification.json` 记录三语唯一 key/占位符、三个角色 receiver 未导出、初始 HEAD/index tree 及受保护文件哈希。配额存储、调度器、会话持久化、助手本地工具组件、脉搏三文件与构建/依赖文件按基线复核。

## 待维护者设备验收

- 普通角色对话中实际模型是否选择合适的工具；自主轮是否没有 presence 调用卡片。离线 JVM 测试不能证明真实模型行为。
- 通知监听、媒体会话、UsageStats、无障碍截图和 OCR 实际权限/供应商；撤销权限、切换敏感应用和图片不落盘。
- 自主轮后台无悬浮窗、只一条成功/失败通知及点击进入正确会话；静默/Unknown/前台无通知，普通聊天与脉搏行为保持。
- 七个标签及高级选项三个入口、独立本地工具滚动、权限入口和角色切换；快速切换工具与修改感知设置时数据不被覆盖。

## 文件清单与回滚

以下为源码/资源/测试路径与本批完成时当前行数，非改动行数。增删行数及包含根说明的完整清单见证据目录 `changed-files.tsv`。

| 文件 | 当前行数 |
|---|---:|
| `ai/src/main/java/me/rerere/ai/provider/providers/deepseekweb/DeepSeekWebToolPolicy.kt` | 86 |
| `ai/src/test/java/me/rerere/ai/provider/providers/deepseekweb/DeepSeekWebToolsTest.kt` | 172 |
| `ai/src/test/java/me/rerere/ai/provider/providers/deepseekweb/DeepSeekWebUnlockTest.kt` | 119 |
| `app/src/main/java/me/rerere/rikkahub/RouteActivity.kt` | 1205 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/ChatRequestFactory.kt` | 568 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ChatToolFactory.kt` | 279 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ToolRiskTiers.kt` | 107 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/local/PresenceTool.kt` | 73 |
| `app/src/main/java/me/rerere/rikkahub/data/event/AppEvent.kt` | 29 |
| `app/src/main/java/me/rerere/rikkahub/di/AppModule.kt` | 203 |
| `app/src/main/java/me/rerere/rikkahub/service/ChatNotificationManager.kt` | 248 |
| `app/src/main/java/me/rerere/rikkahub/service/ChatService.kt` | 2319 |
| `app/src/main/java/me/rerere/rikkahub/service/ConversationSessionManager.kt` | 143 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceInbox.kt` | 34 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceRuntime.kt` | 347 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceCompletion.kt`（新增） | 24 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceSenseReader.kt`（新增） | 166 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceVision.kt` | 70 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterDetailPage.kt` | 201 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterLocalToolsPage.kt`（新增） | 60 |
| `app/src/main/res/values/strings.xml` | 2956 |
| `app/src/main/res/values-zh/strings.xml` | 2958 |
| `app/src/main/res/values-zh-rTW/strings.xml` | 2957 |
| `app/src/test/java/me/rerere/rikkahub/data/ai/PresenceInstructionTest.kt`（新增） | 59 |
| `app/src/test/java/me/rerere/rikkahub/service/ConversationSessionManagerTest.kt` | 224 |
| `app/src/test/java/me/rerere/rikkahub/service/character/PresenceCompletionTest.kt`（新增） | 44 |
| `app/src/test/java/me/rerere/rikkahub/service/character/PresenceToolsTest.kt`（新增） | 276 |

根说明另改 `AGENTS.md`、`CHANGES.md`、`FEATURES.md`、`DELIVERY.md`、`交付说明.md`，新增本实施记录。未提交，因此没有本批 commit hash。

仅在这些文件尚未叠加其他修改时，可先备份工作树，再用 `git apply -R --check artifacts/presence-tools-20261209-O9mSKW/tracked-changes.patch` 检查已跟踪部分的回滚；确认后执行同名补丁的 `git apply -R`。本补丁不包含新文件；新增文件的内容另存 `new-files.patch`，需先用 `git apply -R --check` 检查再决定回滚，不要直接按目录批量删除。后续若叠加维护者修改，应逐 hunk 回滚，不执行 `git reset --hard`。
