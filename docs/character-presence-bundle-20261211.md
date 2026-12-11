# 角色感知合集与 Shizuku 高级能力实施记录 · 2026-12-11

## 范围与优先级

在 HEAD `b3b781190b7777a5093644101c622e2f78c0d677` 上合并实施「角色感知-20261209-合集」02～07 与「Shizuku高级能力工具-20261210」。合集 01 为已发布内容，沿用现状；高级能力包对 Shizuku 通道优先级的补充覆盖合集 06 的旧口径。附件中的发布步骤与旧基线只作任务背景，本批按维护者授权完成源码、JVM、格式及交付记录。

实际源码沿用维护者设置的 `3.3.4-work.4 / 217`、DB34，本批没有改版号、数据库结构、依赖、签名或应用身份图标。仅验证 GitHub 应用变体。未运行 Play、Lint、assemble、APK/AAB/ZIP 打包，没有提交、推送、tag、发布、连接设备、调用真实模型或操作真实用户数据。后续构建与上传由维护者桌面菜单完成。

本节及以下内容优先于历史文档中的最小间隔、免打扰硬过滤、检查点默认显示、两个只读工具依赖感知总开关以及旧 Shizuku 优先级描述。三态提交和配额前置提交继续沿用 v8。

## 任务与源码映射

| 任务 | 实现及主要路径 |
| --- | --- |
| 02 主动消息衔接、截图概率、回复与压缩提示、夜间恢复、本地感知工具 | `ai/.../UIMessageAnnotation.kt`；`app/.../transformers/PresenceHistoryTransformer.kt`；`data/ai/ChatRequestFactory.kt`、`prompts/CompressPrompt.kt`、`service/ChatService.kt`；`data/model/CharacterPrompt.kt`、`PresenceConfig.kt`；`service/character/PresenceSenseReader.kt`、`CharacterPresenceRuntime.kt`、`CharacterPresenceScheduler.kt`、`PresenceForegroundProbe.kt`；`data/ai/tools/local/PresenceTool.kt`、`LocalTools.kt`、`data/datastore/SettingsNormalization.kt` |
| 03 下次检查点实验开关 | `data/datastore/PreferencesStore.kt`、`ui/pages/setting/SettingPage.kt`、`ui/pages/character/CharacterPresencePage.kt` |
| 04 最大间隔与柔性免打扰；05 推荐及自动最大间隔 | `data/model/PresenceConfig.kt`、`service/character/CharacterPresenceScheduler.kt`、`PresenceRuntimeStore.kt`、`CharacterPresenceRuntime.kt`、`ui/pages/character/CharacterPresencePage.kt` |
| 06 Shizuku 公共能力与原工具接线 | `service/shizuku/ShizukuBridge.kt`、`ShizukuProcess.kt`、`ShizukuCommandPolicy.kt`；`phoneuse/ShizukuPhoneController.kt`、`FallbackPhoneController.kt`；`data/ai/tools/local/PhoneUseTool.kt`、`ClipboardTool.kt`、`AlarmTool.kt`；`service/character/PresenceVision.kt`；`ui/pages/setting/ShizukuPage.kt`、`SettingPreferencesGeneralPage.kt`；`service/pulse/PulseShizuku.kt` |
| 07 角色自主发起默认会话 | `data/model/Character.kt`、`service/character/PresenceConversationSelection.kt`、`CharacterPresenceRuntime.kt`、`ui/pages/chat/ConversationList.kt`、`ChatDrawer.kt`、`ChatDrawerVM.kt`、`ChatVM.kt`、`service/ChatService.kt` |
| 高级能力补充：8 工具、容器桥与传输约束 | `data/ai/tools/ShizukuTools.kt`、`ChatToolFactory.kt`、`ToolRiskTiers.kt`、`WorkspaceTools.kt`；`service/shizuku/ShizukuWorkspaceAccess.kt`、`ShizukuExecSession.kt`；`data/repository/WorkspaceRepository.kt`；`workspace/.../WorkspaceShellRunner.kt`、`WorkspaceBackend.kt`、`WorkspaceManager.kt`、`LocalWorkspaceBackend.kt`、`ProotShellRunner.kt`、`ssh/SshWorkspaceBackend.kt` |

表中 `app/...` 均为 `app/src/main/java/me/rerere/rikkahub/` 下的路径，`ai/...` 为 `ai/src/main/java/me/rerere/ai/`，`workspace/...` 为 `workspace/src/main/java/me/rerere/workspace/`。完整相对路径、当前行数、增删行与 SHA256 见证据目录的 `changed-files.tsv`，包含未跟踪的新文件。

## 角色行为与配置兼容

### 主动消息与压缩

- 主动消息新增序列化注解 `presence_initiated`，在持久化前标记。`PresenceHistoryTransformer` 只在 ROLE 请求副本给已标记消息添加一次「（这条是你主动发起的）」；不改数据库历史文本，不伪造用户消息。自主提示解释该标记，普通聊天引导和自主轮工具装配分开。
- 自动截图概率 `screenshotProbability` 默认 50，钳制到 0～100；0 不自动截图，100 仍需满足白名单、敏感应用、日上限和截图可用条件。用户显式使用截图工具跳过概率，保留原读取及 OCR 边界，图片仍只在内存中处理。
- 新建角色的默认输出规则移除 300 字和 1～3 段要求，自主轮移除 1～3 句要求。已有角色自定义提示词不批量覆盖，脉搏原有简洁要求保留。
- WORK 与 ROLE 压缩提示分开：工作保留任务状态、路径、命令、数值等，角色保留关系、称呼、语气、聊过的事与约定；不强行输出无内容标题。手动和后台压缩共用 `insertCompressionCheckpoint()`，按 `turn.character != null` 选择角色提示；midTurn 仍要求写明已完成、剩余与下一步。群组原路径沿用。JVM 检查提示词结构与入口，真实模型摘要质量待验。

### 工具与迁移

- `presence_now`、`presence_notifications` 成为角色本地工具，默认选中；总感知关闭时也可按用户请求查询。设置首次归一化通过 `presenceToolsMigrated` 给旧角色补齐这两项，用户之后取消不会再补。工作助手没有这两个角色入口。
- 独立只读查询仍受子功能、通知白名单、敏感应用门禁及执行后配置复核限制；通知采集条件为主动感知启用或独立通知工具启用，不额外消费主动配额。
- media/screen/screenshot 继续仅普通 ROLE 且感知总开关开启时自动提供。自主发起不注册五个感知工具，也不注册高级 Shizuku 工具。
- 「下次检查点」移到实验开关，默认关闭；仅控制状态显示，不影响实际排期。

### 排期、夜间及默认会话

- `maxGapMinutes` 默认 1440，范围 0～1440，0 表示不限制；`autoMaxGap` 默认 false。旧 `minGapMinutes` 和活跃时段字段保留反序列化兼容，产品运行时不读取最小间隔。本批不再用最小间隔拒绝 claim。
- 按本地全天分层随机生成时刻，以前一个调整后的点限制最大间隔；次数优先，不增点。排期不扣除免打扰区间：免打扰开始前一直亮屏可继续满足触发条件，进入免打扰后才重新亮屏则暂停。夜间休眠、敏感应用及息屏延迟仍优先。
- 推荐值按 `1440 / 每日最多次数` 计算并钳到 1～1440。最多 5 次推荐 288 分钟；任务示例中的 180 为算术不一致，实施采用 288。自动开启立即按最新配置应用，后续次数变更差量更新，避免同一配置重复抽签。
- 最大间隔约束用于当天生成的检查点，不能承诺少量次数覆盖全天，不能保证实际开口间隔。系统闹钟延迟、未命中概率、配额、锁屏、敏感应用和夜间休眠均可能使实际间隔更长。
- 22 点后入睡的晨间恢复取次日免打扰结束点，凌晨入睡取当天；持续亮屏达到晨间阈值才解除睡眠。应用启动会自愈恢复，夜间必要检查链保留，避免休眠时每分钟为 slot 唤醒。
- `presenceConversationId` 默认 null，自主选择顺序为有效默认会话→最近匹配会话→新会话；忙碌会话跳过，必须同角色 owner，排除群组和脉搏。长按角色会话可设/取消默认，VM 读取最新 owner；统一删除会话时清理引用。新建、酒馆导入、助手转角色都不复制默认引用，当前没有单独复制角色入口。
- 配额仍在生成前原子提交 used 与 lastSpokeAt；条件/概率先检查，生成失败只回滚同一天的 used。Committed 保留配额，NotCommitted 在写锁内清理未提交内存消息后回滚，Unknown 保留配额且不通知；取消传播，数据库持久化用不切调度器的 NonCancellable。没有新增 reserved、attempt 表或重启对账。

## Shizuku 能力与执行边界

### 公共入口及原工具

通用设置顶部新增 Shizuku 页面，显示 Binder/授权状态和逐项能力开关，能力默认全关，兼容原版及 Plus。当前源码的 Web 入口位于 `SettingPage`，不在通用设置页，因此没有为凑位置搬动原 Web 项。

Phone Use 的观察、点击/滑动、按键、启动应用、ASCII 输入，以及截图、剪贴板和系统闹钟优先尝试开启的 Shizuku 能力；普通失败回落原通道一次，取消直接传播、不回落。中文输入始终使用无障碍，跨观察树的元素索引以 resourceId+class 或唯一 bounds 映射。完整成功要求退出码 0 且 stdout/stderr 都未截断；闹钟仍按原最佳努力证据判断 verified，不能把命令成功当成时钟应用已保存。

`PulseShizuku` 改为公共 Bridge 的薄封装，原前台 ON_START、每进程最多一次的 Doze 尝试策略保留，**同时要求公共 doze 能力开关开启，默认关闭**。因此不是完全无脉搏行为变化。PulseRuntime、PulseScheduler、PulseNotificationInbox 三文件与 HEAD 一致。

### 八个模型工具

只在 WORK/ROLE 普通交互轮按能力开关注册，GROUP/PULSE/角色自主轮不提供。执行时再次检查最新能力。风险等级显式登记：dumpsys 为 L0_READ，其余七项为 L3_SYSTEM，沿用现有审批策略；可用性门禁放在审批外层，关闭能力时不生成空审批卡。

| 工具 | 参数与用途 | 能力开关 |
| --- | --- | --- |
| `shizuku_force_stop` | `package`：已安装包名；强制停止指定应用 | force_stop |
| `shizuku_kill_all` | 无参数；清理其他应用后台进程，描述要求先说明影响 | kill_all |
| `shizuku_settings_put` | `namespace`、`key`、`value`：只写白名单系统设置 | settings_put |
| `shizuku_install_apk` | `path`：绑定本地工作区 FILES 内的 APK，最大 128 MiB | install_apk |
| `shizuku_uninstall_apk` | `package`：已安装包名；卸载应用 | install_apk（与安装共用） |
| `shizuku_screen_record` | 可选 `seconds`：1～180，默认 30；输出工作区 `recordings/<随机ID>.mp4` | screen_record |
| `shizuku_wifi` | `target=wifi/data`、布尔 `enable`：切换 Wi-Fi 或移动数据 | wifi |
| `shizuku_dumpsys` | 可选 `section`：只允许 `activity activities` 或 `window windows`，默认前者；回传最多 8000 字符 | dumpsys |

系统设置白名单：system 的亮度 0～255、自动亮度/自动旋转/振动/音效 0/1、旋转方向 0～3、字体缩放 0.5～3.0、灭屏超时 1000～3600000 毫秒；global 的低电量模式 0/1，以及三项动画缩放 0～10。schema 兼容 system/secure/global 三种命名空间，首批 secure 无开放键，所有 secure 写入均保守拒绝。值最长 128 字符，不接受无限、NaN 或越界值。

### 进程、工作区与容器桥

- `ShizukuCommandPolicy` 只接受结构化 argv 白名单，不提供任意 shell 通道。包名、设置值、命令结构和自建临时文件名均校验；临时文件限制为 `/data/local/tmp/rikkahub-<UUID>.apk/mp4`。
- 进程 stdin 最大 128 MiB；stdout/stderr 并行有界排空，超时最大 240 秒；取消会销毁进程并关闭流。截断显式返回且不能作为优先通道完整成功，录屏超时为时长+30 秒。
- 安装在工作区绑定锁内校验并打开 APK 输入流，随后传输已打开流，失败路径关闭流；录屏最大下载 128 MiB，在重新核验 actor/工作区绑定和能力后写 FILES。两者 finally 清临时文件。FILES 拒绝任意设备绝对路径、`..`、反斜杠、NUL 和换行，解析仍受 canonical containment 约束。
- 每个前台容器 shell 单独建立 loopback 随机端口、256-bit token 和私有 helper 目录，finally 关闭。需要 proot 与具体命令能力都开启；每次调用重核 actor/entity，撤权或输出截断返回非零。GROUP/PULSE/自主轮和 SSH 不获得本地桥。
- IPC 协议为 token 行、argc 行和 NUL 分隔 argv；最多 32 参数、单项最多 64 KiB、总计最多 128 KiB、读请求 5 秒。随后命令策略再施加自己的参数约束。helper 使用 nc 或 bash `/dev/tcp`，等待上限 245 秒；保持二进制 stdout、stderr 和退出码。
- helper 通过 PRoot 临时只读挂载与 PATH 提供，不写共享 rootfs。login shell 参数位置固定：$1 cwd、$2 command、$3 pid、$4 helper PATH。shell 原生命周期锁保留，IPC 不嵌套获取该锁。

## 本次验证

在配置本机 Android 环境后执行：

```bash
source /home/ziwa/.config/rikkahub/android-env.sh
./gradlew :app:compileGithubDebugKotlin :app:testGithubDebugUnitTest \
  :ai:testDebugUnitTest :workspace:testDebugUnitTest spotlessCheck \
  --rerun-tasks --no-daemon --console=plain
```

权威日志：`artifacts/presence-bundle-20261211/verify-complete.log`，**BUILD SUCCESSFUL in 1m 30s，260 项任务全部实际执行**。共享库 AI/Workspace Debug JVM 是 GitHub 应用相关验证，不是 Play 变体验证。

| 模块 | 套件 | 项数 | 通过 | 跳过 | 失败/错误 |
| --- | ---: | ---: | ---: | ---: | ---: |
| App GitHub Debug | 192 | 1311 | 1310 | 1 | 0 |
| AI Debug JVM | 59 | 444 | 444 | 0 | 0 |
| Workspace Debug JVM | 12 | 86 | 86 | 0 | 0 |
| 合计 | 263 | 1841 | 1840 | 1 | 0 |

唯一跳过为 `DeepSeekImporterTest.imports only current branch textual fragments from a supplied real archive`，原因是缺少仓库既有真实归档样本。App 相对前批 1271 项净增 40 项，Workspace 新增 1 项 PRoot 参数/PATH 测试。覆盖主动历史注解、两种压缩提示、默认值/迁移、全天排期/自动推荐/夜间恢复、会话选择、Shizuku 注册/风险/参数白名单、回落与取消、双管道/输入/超时、IPC 认证/动态撤权/二进制/截断/关闭等离线场景。

中途 `verify-final.log` 因 AI 测试中消息注解 when 未穷举而失败，已在 `StreamTraceReplayTest` 添加新注解序列化分支，并通过上述全量重跑。失败日志保留以便复查，不计作成功；最终仍有仓库既有 Kotlin 警告（如 WorkspaceBackupTest 可空 File 访问），成功结论仅来自最终日志与本次 XML。

静态复核：英/简中/繁中各 2984 个唯一字符串键，相对 HEAD 各 +40、删除 0；无重名，集合及格式占位符一致。检查格式占位符时先去掉转义 `%%`。94 个保护文件逐字节与 HEAD 一致，涵盖构建/依赖、schema、Manifest、DB、宏、会话持久化、launcher 和脉搏三文件等；Manifest 恰好三个角色 receiver，均 `exported=false`。minGapMinutes 产品引用仅剩兼容字段声明。SpotlessCheck、`git diff --check`、HEAD/index 保持检查通过。

## 维护者设备验收清单

下列项目只完成对应源码/JVM 验证，尚未进行设备或真实模型验收。任务原编号在两个包中重复，按来源分组。

| 来源 | 待验内容 |
| --- | --- |
| 02 V1～V4、V9～V10 | 主动消息重开后保留标记，ROLE 接话前缀只出现一次；库存文本无前缀；旧自定义角色提示不被覆盖，输出不再受框架句数限制 |
| 02 V5～V8 | 自动截图 0/50/100；显式截图跳过概率但不越过敏感/白名单/上限/OCR 门禁；三语显示 |
| 02 V11～V14 | 过夜后晨间连续亮屏恢复；凌晨起夜不醒；强杀后启动恢复；所有角色睡眠时保留必要 night 闹钟 |
| 02 V15～V23 | 闲聊/工具任务/角色关系三类真实压缩，midTurn 衔接、摘要语言及关键信息；群组回归 |
| 02 V24～V29、03 | 感知总开关关闭后两本地工具可查询；白名单采集与关闭、旧角色仅迁移一次；自主轮无感知工具；实验开关默认隐藏下次检查点 |
| 04～05 | 最大间隔 0/边界、次数优先、全天排期、柔性免打扰两种亮屏起点、推荐 5 次=288、自动开启与快速修改次数不重复重排；锁屏延迟及跨日/时区回归 |
| 07 | 长按设/取消默认；默认忙碌/被删/owner不符时按规则选择；新建与导入不继承引用；多个角色隔离 |
| 06 与高级包 | 原版/Plus Binder 连接、断开、拒权、撤权、每项开关；Shizuku 失败回落一次，取消不回落；中文输入跨树映射、截图/剪贴板/闹钟实际 ROM 行为；Doze 两层开关 |
| 高级包 8 工具 | WORK/ROLE 审批与执行复核；GROUP/PULSE/自主轮不暴露；强停/清后台/设置值/安装卸载/网络实际效果；录屏时长、输出、临时清理及容量边界 |
| 高级包容器桥 | 真机 PRoot 中 nc 与 bash 两种 helper、FILES 安装和录屏、路径越界拒绝、撤权后非零、shell退出清理、并行 shell 隔离、真实 Binder 进程取消及 timeout |

本机 loopback socket 与 shell 夹具不等于 Android Binder/PRoot/ROM 真机通过；JVM 也不代表厂商后台、系统权限、OCR 外发或模型工具选择已经验收。实际卸载/强停/网络/系统设置应由维护者选取测试对象，避免影响需要保留的数据或连接。

## 证据、回滚与交付

证据目录 `artifacts/presence-bundle-20261211/` 包含原始任务文本 `task-reference/`、本批起点记录、`before-continue.patch`、过程及最终日志、本次 JUnit XML、`test-summary.json`、`static-verification.json`、`changed-files.tsv`、`change-summary.json` 和 `rollback-check.json`。

`tracked-changes.patch` 记录相对上述 HEAD 的已跟踪文件 diff；`new-files.patch` 单独记录未跟踪的新源码/测试/文档，不能只回滚前者而漏掉新增文件。两份补丁已对最终工作树分别执行反向 `git apply --check -R`，只检查、不实际回滚。补丁不含 artifacts、个人菜单或凭据，不是源码 ZIP。

需要回滚时先另存当前工作树、核对 HEAD 与 `changed-files.tsv` 的 hash，再重新执行两份补丁的反向检查；仅在这些路径没有叠加后续编辑时才反向应用。若已有后续编辑，按 hunk 选择性撤回，保留维护者修改，不使用 `git reset --hard`。源码回滚不等于恢复已在设备发生的安装、卸载或系统设置变更。

根 `DELIVERY.md`、`交付说明.md`、`CHANGES.md`、`FEATURES.md` 与 `AGENTS.md` 已同步本批记录。构建菜单后续生成源码 ZIP 时应包含最新根交付说明与本实施记录，继续排除个人构建脚本、凭据、缓存和 artifacts；本批没有生成该 ZIP。
