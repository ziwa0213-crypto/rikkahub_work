# F024 2.5 期、脉搏单例与工作区归属备份实施记录（2026-12-02）

## 1. 范围与基线

基于本地 `af7ecbea`，叠加维护者指定的 F024 2.5 期五份任务书、脉搏工作区单例包及《备份工作区按归属 ID 匹配》补充单。附件是需求参考；冲突处以维护者后发要求和当前源码真实接口为准。维持现有应用版本、DB34、身份图标、签名读取及此前角色回滚逻辑。

本轮只修改源码、运行编译/JVM/静态检查并更新根说明；不构建应用 APK/AAB、不生成交付源码 ZIP、不操作设备/真实账号或真实用户数据、不提交/推送/tag/发布。构建和上传仍由维护者桌面菜单完成，个人工具不移回仓库、不进入源码包。

## 2. 角色设置竞态与创建

- 详情回调保留同一次组合的原 `editor`，在 SettingsStore 的最新值内做三方合并：仅应用“原 editor → 本次目标”变化，不能用“最新值 → 陈旧目标”比较。
- 覆盖原 `withAssistantSettings` 的 32 个映射字段，另含 `systemPrompt`、`presetMessages`；非编辑字段、角色卡数据、风格笔记和其他并发设置保持。
- Skill、MCP、快捷消息、模式注入、世界书选择采用增删集合差量，不是整集合覆盖，也不是无条件并集；本地工具列表按同类增删差量处理。
- 真正更换工作区才重置初始化标记；原 provision 回写仍校验当前工作区，没有增加锁或新的 Settings 写入机制。工作助手页面不变。
- 创建先填名称并确认，空白禁止，取消不写角色列表，忙碌期间阻止重复创建；角色卡导入路径保持。
- 顶栏“完成”等待已发出的实时更新，检查最新名称非空后返回；不引入暂存事务，删除仍在原角色卡页签。

## 3. 风格自我强化

- Character 新增三个有默认值的字段：`styleNotes`、`styleNotesBackup`、`styleNotesUpdatedAt`。既有开关/风格包/自动周期字段的类型和默认值不改，不迁移数据库。
- 每条 trim 后最多 60 个 Unicode 码点（不切断代理对）；去空白/Unicode 标点、转小写后精确去重；最多 12 条，超限淘汰列表首条。每次实际改动先备份前一版；撤销交换前后列表，可撤销首次从空列表写入。
- `character_style_note` 只在现存角色的 ROLE 模式注册，登记 L2；Partial/AskAll 明确审批，AllowAll 可免确认。执行始终从最新角色读改写，重复返回 `duplicate`，成功返回 `ok`；不写记忆或工作区。
- 自动提炼只挂在已有生成结束后的回调区：正常 Completed、非临时脉搏轮才捕获该轮快照并发起独立 AppScope 子任务。不更改 agent/压缩/审批/生成循环，不用普通 job 成功回调推断生成成功，也不从异步通知读取可能已进入下一轮的会话。
- 周期 0 默认关闭、UI 0–50；按会话及用户消息 ID 计数，重试/审批续跑不重复计数，进程重启归零。tracker 有界（128 会话/每会话 256 个近期 ID），同会话提炼不重叠，失败不自重试，取消传播并释放占用。
- 快速模型未找到时回落聊天模型；只取最近 20 条 user/assistant 文本；输出严格 JSON 字符串数组、清洗去重后最多三条。手动入口可选 20/50 条，使用该角色最近更新的会话；候选先预览，逐条采纳/编辑/拒绝，完成显示采纳数量。
- 自动失败静默、不阻塞原生成；结果写回前重取设置，角色被删或自动周期已关闭时不落盘。候选使用稳定文本身份和写入中保护，异步回调不读取后一个弹窗的草稿，避免错删/重复采纳。
- 注入只扩展现有 StylePackTransformer：风格包规则优先，再拼角色笔记、合计最多 12 条，原 USER/AT_DEPTH，深度沿用风格包或默认 2；总开关仍控制两者。原 post-history/applyInjections 语义不改。
- 提炼请求继续走既有后台请求参数（不带工具），用量记在现有 CHAT 来源并带角色/会话归属，没有新增用量枚举或表。

## 4. 工作区备份与按归属 ID 恢复

本地、WebDAV、S3 都新增可选 WORKSPACES，枚举仅追加，旧默认仍只选数据库和文件，SafeMode 等旧调用的 `includeWorkspaces=false` 默认不变。

归档路径：

```text
workspaces/unassigned/<workspaceId>/files/...
workspaces/chat/<assistantId>/files/...
workspaces/group/<groupId>/files/...
workspaces/character/<characterId>/files/...
workspaces/pulse/default/files/...
```

- 归属从 DB `owner` 判断，实体 ID 从 Settings 的工作区引用反查。名称和磁盘 root 不作为归属；root 仅用于读取真实目录。实体消失、owner 未知或脉搏未绑定时降级为 unassigned/workspaceId，文件不丢。
- 只遍历数据库登记的本地工作区 `files/`，包含直接文件及任意子目录；不进入 `linux/`，跳过符号链接文件、目录及链接的工作区根。空目录不生成条目，不尝试下载 SSH 远端文件。
- 导出强制含 DB，工作区记录读取同一私有数据库快照；恢复第一遍先解压设置/数据库/普通附件，校验并迁移私有 DB，再从这两份 staged 快照建立归属 → workspaceId → root 映射，第二遍解压工作区。ZIP 条目顺序不影响结果，不查询当前安装的设置/数据库来猜 root。
- 未归属按工作区 ID 直接查 root；脉搏用固定 `default`。没有实体/数据库记录/一致归属的条目跳过并记日志，不因少一个映射中断整个恢复。
- 实际 staging 只含 `payload/files/workspaces/<root>/files/...`，不会误加第二个 files 前缀。原 PendingRestore.targetFile 分支逻辑保持（格式化仅展开原数据库文件名白名单），复用原 journal/发布/回滚机制；只覆盖选中用户文件，不删原工作区、不动原 rootfs 或未选文件。
- 路径必须经过 resolveInside，拒绝 `..`、`.`、空段、反斜杠、绝对路径及落盘路径中的链接；忽略未知分区/环境条目，拒绝重复 ZIP 条目和同一落盘目标的别名冲突。
- 三处 UI 勾选工作区后自动选中数据库并禁用该按钮，取消工作区后可再操作数据库；后端同样强制依赖，防止导入的异常配置绕过 UI。
- 保留原启动完整性检查：READY/INSTALLING 工作区没有 rootfs 时回到 DISABLED，文件仍可浏览，环境由维护者重新安装。本地旧 rootfs 不会由恢复代码删除。
- 本批不提供体积估算（任务书允许拿不到时略过），不加文件大小硬阈值。备份期间编辑仍非整个应用的全局原子快照，重要数据应停止写入后导出并核对。

## 5. 脉搏工作区单例

- create 在原 lifecycleMutex 内，先检查已有 pulse，存在就返回最早创建的实体，不新建、不改名；并发调用同样复用。仅 pulse 限单例，其他归属多工作区及重名报错原样。
- 选择器/基本设置共用的 WorkspaceCreateButton 以及管理页 FAB/类型弹层/创建弹窗，在 pulse 已存在时不渲染创建入口。
- checkIntegrity 在同一锁内，旧 sharedRootfs 清理后按 createdAt、同时间按 ID 排序，保留最早 pulse，仅把多余实体 owner 改 null，保持其他字段和文件；不调用会再次取同一锁的 setOwner，避免死锁。
- 记录收敛日志；诊断日志失败不阻止修复。没有新增提示、持久化标记、owner 值或 schema，不改 PulseWorkspaceProvisioner；原模板与绑定链路继续复用单例。

## 6. androidTest 与示例修正

- 先实际编译，旧源码集共 10 条错误（按独立 `e:` 行计数：GroupStorage 1 条、MemoryDAO 旧用例 9 条），见 `androidtest-before.log`。GroupStorageTest 的全文搜索参数改成当前 `assistantIds` 集合。
- MessageNodeStatsTest 保留原行记忆迁移覆盖，改用当前 `memoryEntityDao().transferRows(..., move=true)`：断言目标行重新建 ID、来源清空、已有目标/其他 scope 不变、重复迁移不重复写入。旧 `moveMemoryScope` 不存在，但逐条记忆功能并未删除，不能据此删除用例或恢复旧 API。其余统计/群组测试与 CharacterStTurnIcuTest 不变，不增加依赖/配置。
- 审核中发现早期修复曾把这一用例误当作已删除功能移除，已在交付前纠正并恢复覆盖；最终以当前用例及最后一次编译为准。
- 当前源码的字段是 `Settings.pulse`，不是补充单示例的 `pulseConfig`；WorkspaceDAO 没有 setOwner，因此收敛在持锁内 upsert(copy(owner=null))，不是照抄不存在的 DAO 方法。
- 字段合并示例若只比较最新值与旧目标，仍会复现覆盖；本批采用三方差量。原 04 的四段路径/旧计数仅作原稿，最终以 ID 归属补充的五段路径为准。
- 原注入引擎把非 ASSISTANT 的 depth/bottom 注入呈现为 USER，BOTTOM 在最后消息之前；新测试对齐原行为，不为让断言通过修改引擎。

## 7. 验证记录

- 最后独立成功检查：`final-success-check.log`，**BUILD SUCCESSFUL，51 秒，403 tasks：3 executed / 400 UP-TO-DATE**。包含 GitHub Debug/Release Kotlin、最终 androidTest 源码、三个模块 JVM 任务及 spotlessCheck；不包含 assemble/归档/设备任务。
- JVM 实际执行证据：`verification-final.log` 通过临时仅作用于 Test 的 init script 关闭 up-to-date 判定，让 App/AI/Workspace 三个测试任务实际执行；未改工程构建配置。最后独立检查复用同一产品源码的结果，不重复宣称又执行了一遍测试。

| 范围 | 套件 | 用例 | 通过 | 跳过 | 失败/错误 |
|---|---:|---:|---:|---:|---:|
| App 全量 GitHub Debug JVM | 169 | 1143 | 1142 | 1 | 0/0 |
| AI 全量 Debug JVM | 58 | 439 | 439 | 0 | 0/0 |
| Workspace 全量 Debug JVM | 11 | 85 | 85 | 0 | 0/0 |
| **合计（上述三模块，非全工程）** | **238** | **1667** | **1666** | **1** | **0/0** |

唯一跳过为既有 DeepSeekImporterTest 外部真实归档语料测试（未提供 DEEPSEEK_IMPORT_TEST_ARCHIVE）；未读取真实用户归档。新增 7 套 JVM 类共 38 项，加原 WorkspaceBasicTest 新增 3 项，共新增 41 项；新风格规则/工具审批/模型回退/计数/失败/取消/并发写入、五类工作区 ID 映射/孤儿/路径与链接/恢复回滚、脉搏并发创建与非破坏收敛均通过。

- androidTest：修复前日志有 **10 条独立 e: 诊断**（GroupStorage 1，MessageNodeStats 9），逐行摘要见 androidtest-before-errors.txt。最终源码集编译通过，包含未修改 CharacterStTurnIcuTest、恢复覆盖后的 MessageNodeStatsTest、GroupStorageTest 和新增 3 项 WorkspaceBackupIntegrationTest。后者隔离了 DB/Settings/文件/恢复 journal，覆盖强制含 DB、归属路径与 rootfs 排除、ZIP 条目顺序/实时数据差异/缺失映射及非法路径不发布；**全部只编译、未设备执行**。
- Spotless：最终 spotlessCheck 成功；git diff --check 成功。格式化日志的历史目录监听异常不影响任务状态，未修改历史 artifacts 源码。
- Lint **未通过**：修本轮 UI 文案读取前 83 errors / 424 warnings / 5 hints；新增 5 个 LocalContextGetResourceValueCall 已改用 stringResource + rememberUpdatedState，复查为 **78 errors / 424 warnings / 5 hints**。逐项源行核对：78 条均在 HEAD 已有代码行，没有新增报错行（lint-audit.json），未加 baseline、屏蔽或更改 Lint 配置。首项仍为未改 PhoneUseAccessibilityService 的 takeScreenshot minSdk/API 差异；其余既有问题不扩到本轮处理。此 Lint 完成后只调整旧仪器测试接口/导入并重新成功编译，不重复运行耗时 Lint。
- `verification-final.log` 的总命令因上述 Lint 失败，**BUILD FAILED，8 分 37 秒**，不能写成整条命令成功；其中 Kotlin/测试/Spotless 任务分别成功。最终正向检查与 Lint 失败分开记录。
- 静态：三语各 2893 个唯一 key、相同 key 集，较基线各 +23/0 删除；无 values-ar。85 个受保护文件未改，包括 schema、身份图标、宏/正则、原 applyInjections、PulseWorkspaceProvisioner、工作助手页及 ICU 源码；版本/DB34/索引不变，个人工具未改。
- 早期失败日志保留用于复查：compile-focused-pass2 为照任务示例使用 pulseConfig 导致的真实字段错误；pass3/pass4 为新增测试的旧注入语义假设及 JVM Android Log 桩；compile-tests-final 为恢复旧测试时漏导入 assertTrue。均已纠正；compile-pass1 是中间源码编译成功，不能代替最终检查。不把这些失败或历史缓存记录当成本轮成功。

本机完整证据目录：`artifacts/3.3.1-work.3/f024-phase25-20261202/`。包含最终正向日志、强制执行 JVM 的综合日志、JVM XML/summary、Lint XML/TXT/HTML/SARIF/audit、静态 audit、androidTest 修复前诊断与命令记录、源码文件增删行清单。此目录属于本机验证产物，不进入精简源码 ZIP；可复查的本节/根说明和测试源码保留在源码树。


## 8. 必须由维护者完成的验收

1. 真机创建取消/空名称/完成按钮、快速 Skill 开关和工作区改选、provision 并发交互。
2. 风格规则工具审批、真实快速模型提炼、手动 20/50 候选、触摸拖拽和撤销；确认实际额外请求与费用。JVM fake 请求不代表真实模型效果。
3. 本地和 S3/WebDAV 真实备份/重启恢复，五类 ID 目录、名称改变/实体孤儿/缺失映射的恢复；rootfs 缺失后的状态及重装。不要在唯一数据副本上实验。
4. 三入口隐藏、旧多 pulse 收敛到未归属、原模板和脉搏运行；代码单测不代表设备前后台稳定性。
5. 在维护者设备/模拟器执行 CharacterStTurnIcuTest、GroupStorageTest、MessageNodeStatsTest。当前只编译源码，未连接或操作设备，JVM 正则不能代替 Android ICU。

## 9. 参考仓库恢复

从本地重装备份的 `archives/02-RikkaHub参考仓库.tar.zst` 恢复 F024 参考到项目外，仅读取，未 fetch/更新/删除：

- `/home/ziwa/CDX/rikkahub-references/F024/rikkahub-sillytavern-android`：`c988e47d72230b5d18423879d58a11298b841668`
- `/home/ziwa/CDX/rikkahub-references/F024/rikkahub-plus`：`a2cab03cc27641dff8888590f2397f8bf2304d97`

两个 checkout 均干净，仍按花灯主、Plus 补充；不随源码包归档。`docs/f024-phase2-implementation.md` 的旧 `/home/li/` 坐标是历史机器记录，本节是本机实际位置。宏七文件、第三方正则引擎和参考 UI 未搬动。

## 10. 回滚边界

本轮未创建提交，修改留在工作树。只能逐块逆向本批源码与默认字段/选项/接线，不能整树恢复覆盖以前改动；移除 UI 不会恢复已经执行过的角色转换或已经写入的笔记。脉搏收敛只改归属，原目录仍在；需要恢复原归属时依赖备份记录。新备份文件位于应用内部时卸载仍会丢失，必须先复制到电脑/独立介质并核对。

## 11. 文件清单（相对基线的新增/删除行）

下表包括格式化带来的行变化；新增文件以实际文本行数统计，不含本机日志/缓存/个人工具。说明文件另含根 `DELIVERY.md`、`交付说明.md`、`CHANGES.md`、`FEATURES.md`、`AGENTS.md` 和本文件。

| 文件 | 类型 | +行 | -行 |
|---|---|---:|---:|
| `app/src/androidTest/java/me/rerere/rikkahub/data/db/GroupStorageTest.kt` | 修改 | 1 | 1 |
| `app/src/androidTest/java/me/rerere/rikkahub/data/db/dao/MessageNodeStatsTest.kt` | 修改 | 40 | 14 |
| `app/src/androidTest/java/me/rerere/rikkahub/data/sync/WorkspaceBackupIntegrationTest.kt` | 新增 | 136 | 0 |
| `app/src/main/java/me/rerere/rikkahub/RouteActivity.kt` | 修改 | 3 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/StyleNoteRefineTracker.kt` | 新增 | 35 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/StyleNoteRefiner.kt` | 新增 | 103 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ChatToolFactory.kt` | 修改 | 61 | 17 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ToolRiskTiers.kt` | 修改 | 2 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/local/CharacterStyleNoteTool.kt` | 新增 | 38 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/transformers/StylePackTransformer.kt` | 修改 | 4 | 3 |
| `app/src/main/java/me/rerere/rikkahub/data/datastore/Settings.kt` | 修改 | 1 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/model/Character.kt` | 修改 | 4 | 1 |
| `app/src/main/java/me/rerere/rikkahub/data/model/CharacterAssistant.kt` | 修改 | 134 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/model/CharacterStyleNotes.kt` | 新增 | 63 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/repository/WorkspaceRepository.kt` | 修改 | 19 | 2 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/BackupManager.kt` | 修改 | 83 | 41 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/PendingRestore.kt` | 修改 | 13 | 3 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/S3Sync.kt` | 修改 | 2 | 1 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/WorkspaceBackup.kt` | 新增 | 93 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/s3/S3Config.kt` | 修改 | 1 | 0 |
| `app/src/main/java/me/rerere/rikkahub/data/sync/webdav/WebDavSync.kt` | 修改 | 3 | 2 |
| `app/src/main/java/me/rerere/rikkahub/di/AppModule.kt` | 修改 | 2 | 1 |
| `app/src/main/java/me/rerere/rikkahub/di/DataSourceModule.kt` | 修改 | 9 | 2 |
| `app/src/main/java/me/rerere/rikkahub/service/ChatService.kt` | 修改 | 6 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/components/ai/WorkspaceCreateButton.kt` | 修改 | 1 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/components/ui/ConnectedChoiceButtons.kt` | 修改 | 4 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/backup/BackupVM.kt` | 修改 | 4 | 2 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/backup/components/BackupComponents.kt` | 修改 | 7 | 2 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/backup/tabs/ImportExportTab.kt` | 修改 | 5 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/backup/tabs/S3Tab.kt` | 修改 | 5 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/backup/tabs/WebDavTab.kt` | 修改 | 5 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterDetailPage.kt` | 修改 | 27 | 7 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterPage.kt` | 修改 | 38 | 7 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterPromptModulePage.kt` | 修改 | 39 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterStyleNotesPage.kt` | 新增 | 191 | 0 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/extensions/workspace/WorkspacePage.kt` | 修改 | 8 | 4 |
| `app/src/main/res/values-zh-rTW/strings.xml` | 修改 | 23 | 0 |
| `app/src/main/res/values-zh/strings.xml` | 修改 | 23 | 0 |
| `app/src/main/res/values/strings.xml` | 修改 | 23 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/ai/StyleNoteRefineTrackerTest.kt` | 新增 | 50 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/ai/StyleNoteRefinerTest.kt` | 新增 | 125 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/ai/tools/local/CharacterStyleNoteToolTest.kt` | 新增 | 87 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/ai/transformers/CharacterStyleInjectionTest.kt` | 新增 | 45 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/model/CharacterStyleNotesTest.kt` | 新增 | 52 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/model/MergeAssistantTest.kt` | 新增 | 91 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/repository/WorkspaceBasicTest.kt` | 修改 | 48 | 0 |
| `app/src/test/java/me/rerere/rikkahub/data/sync/WorkspaceBackupTest.kt` | 新增 | 174 | 0 |
