# F024 第三期：角色实时感知与主动发起（2026-12-08）

## 范围与约束

本批在上游 `3.3.4-work.1 / 214 / DB34` 源码上实现第三期角色陪伴感知。依项目当前交付约定，仅改源码、测试和说明；不改版本、数据库 schema、依赖、签名、应用身份图标或个人构建菜单，不 assemble APK/AAB，不生成源码 ZIP，不操作设备/真实数据，不 commit、push、tag 或发布。

PulseRuntime、PulseScheduler、PulseNotificationInbox 保持不变。共享通知监听器新增角色专用内存队列分支，但脉搏原始 offer/filter 行为保持。工作、群组、脉搏生成路由没有接入主动配额。

## 实现

- `Character.presence` 使用默认关闭的 `PresenceConfig`；日目标、随机 slots、已用数、冷却、截屏次数、夜间状态和排期指纹保存在独立 `SharedPreferences("presence_runs")`。排期变更只影响当日后续 slots；抢占前同步提交 `used + 1` 和 `lastSpokeAt`，数据库未确认提交才按 claim/day 回滚。没有 `reserved`、attempt 持久表或重启对账。
- 通知只从用户白名单采集，内存限时/限量并清洗；媒体只取正在播放的元数据；前台使用情况仅读取包名。敏感应用作为主动触发与读取门禁。截屏经显式白名单、前台/敏感门禁、随机采样和每日上限后交给所选 OCR/多模态供应商，图像不写入文件；实际权限/OEM 行为仍待真机验收。
- `presence_now` 仅在角色模式且该角色开启陪伴感知时注册，作为 L0 只读工具，不消费配额。主动生成通过 ChatService 的 ROLE 请求路径；只追加 assistant 结果，不伪造 user 消息；`<silent>` 仍消费已认领配额但不追加消息。
- slot / 通知 / 换歌 / 久未对话 / Debug 手动入口共用串行 runtime 与 `tryClaim`。slot 先按 day/configHash/consumed/slotAt 原子核对后消费；配额认领与冷却在同一 SharedPreferences 更新临界区同步落盘。
- 持久化阶段使用 `NonCancellable` 且不切换调度器；写锁内追加、flush 后按 conversation + node + message ID 精确读库确认。确认未提交时先从内存移除消息再释放锁；查库失败返回 `Unknown`，保留内存状态与配额且不发通知。FTS 等后处理异常不能覆盖数据库事实。取消传播，异步通知不影响提交判定。
- 4102 slot、4103 夜间检查、4104 跨日重排使用不同 PendingIntent request code。receiver 只排入相应 WorkManager Worker。关闭最后一个角色会清理 slot/night alarm 和 dispatch/signal/night work；保留跨日重排以便下一个日期重新抽签。夜间检查只为仍有配额和 slot 的角色保留；不同角色休眠阈值依次生效。设备时间/时区变化强制重排时沿用当天 target/used。
- 设置页提供角色级配置、状态和 Debug 手动触发；截屏数据流有固定隐私说明，次数/时段/免打扰变化的当天重排规则有说明。角色编辑沿用字段差量合并，不覆盖并发变化的 presence 配置；删除角色时尽力清理运行时缓存。

## 回归验证

最终验收仅针对 GitHub 发布变体，以 `artifacts/f024-phase3-20261208-125443/github-only-rerun.log` 为准；先前全变体聚合日志不作为本批验收依据。执行 `:app:compileGithubDebugKotlin`、`:app:testGithubDebugUnitTest` 和 `spotlessCheck`（`--rerun-tasks`），BUILD SUCCESSFUL，7 分 46 秒、245 个任务全部执行。GitHub Debug App JVM 测试 178 套件 / 1,231 项，1,230 通过、1 跳过、0 失败/错误；本批新增 27 项均通过。命令未执行 Play Debug 任务。本次不运行 Lint（按维护者的构建/检查节奏约定），不运行 assemble。

- `CharacterPresenceCoreTest`：文本清洗、采样概率、slot 生成、旧 Character JSON 默认值、夜间状态机、敏感包名等。
- `PresenceSchedulingTest`：配额/最小间隔、跨日 rollback、claim 冷却持久化、陈旧配置拒绝、重排 target-used、非法空 slots 幂等、时间/时区强制重排、新日清零与 slot 认领冲突。
- `PresencePersistenceTest`：已落库但后处理异常、查库 Unknown、确认未提交先清内存、写锁与 idle flush 串行、NonCancellable 持久化、取消传播、分支选择清理、旧 incarnation 拒绝及 `<silent>` / pending approval。
- 实际 JVM 总数、跳过数、模块是否由 Gradle 重新执行/复用缓存、Spotless 与编译结果见下方根 `DELIVERY.md` 的本批记录，不以旧中间日志冒充最终成功。
- 静态核对三语 key 集合/占位符、三个未导出 receiver、唯一 work 名称、无新依赖、版本及 DB34、PulseRuntime/PulseScheduler/PulseNotificationInbox 的基线 SHA256、index tree 未变及 `git diff --check`。

## 未完成的设备验收与限制

真机上尚未验证通知使用权/使用情况访问/Phone Use 无障碍权限、UsageStats 更新延迟、媒体监听权限、银行/密码管理器前后台切换、截屏图像外发到选择的 OCR 服务、OEM 锁屏/息屏闹钟与 WorkManager 唤醒、重启/时区变化/跨两天恢复、后台通知点击导航、真实供应商取消和消息事务后处理异常。JVM 测试不代表上述设备行为已通过。UsageStats 前台事件可能延迟或因系统限制不完整，媒体信息需通知监听权限；手机厂商可能延后或限制闹钟/后台任务。通知、截图与主动消息内容均需用户自行按权限和白名单配置验证。

## 文件清单与回滚

## 变更文件当前行数（2026-12-08）

以下是本批工作树内所有已跟踪修改与未跟踪新增文件的当前行数；文档、XML 和 Manifest 使用物理行数。

| 文件 | 行数 |
|---|---:|
| `AGENTS.md` | 1139 |
| `CHANGES.md` | 1227 |
| `DELIVERY.md` | 3114 |
| `FEATURES.md` | 1238 |
| `app/src/main/AndroidManifest.xml` | 232 |
| `app/src/main/java/me/rerere/rikkahub/RouteActivity.kt` | 1202 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ChatToolFactory.kt` | 278 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/ToolRiskTiers.kt` | 103 |
| `app/src/main/java/me/rerere/rikkahub/data/ai/tools/local/PresenceTool.kt` | 31 |
| `app/src/main/java/me/rerere/rikkahub/data/db/dao/MessageNodeDAO.kt` | 114 |
| `app/src/main/java/me/rerere/rikkahub/data/model/Character.kt` | 81 |
| `app/src/main/java/me/rerere/rikkahub/data/model/PresenceConfig.kt` | 31 |
| `app/src/main/java/me/rerere/rikkahub/data/repository/ConversationRepository.kt` | 654 |
| `app/src/main/java/me/rerere/rikkahub/di/AppModule.kt` | 203 |
| `app/src/main/java/me/rerere/rikkahub/service/ChatNotificationManager.kt` | 232 |
| `app/src/main/java/me/rerere/rikkahub/service/ChatService.kt` | 2319 |
| `app/src/main/java/me/rerere/rikkahub/service/ConversationSession.kt` | 416 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceInbox.kt` | 34 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceRuntime.kt` | 374 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceScheduler.kt` | 224 |
| `app/src/main/java/me/rerere/rikkahub/service/character/CharacterPresenceTurnResult.kt` | 19 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceForegroundProbe.kt` | 46 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceMediaProbe.kt` | 34 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceRuntimeStore.kt` | 96 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceScreenState.kt` | 95 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceText.kt` | 13 |
| `app/src/main/java/me/rerere/rikkahub/service/character/PresenceVision.kt` | 62 |
| `app/src/main/java/me/rerere/rikkahub/service/character/SensitiveAppPolicy.kt` | 30 |
| `app/src/main/java/me/rerere/rikkahub/service/pulse/PulseNotificationListenerService.kt` | 89 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterDetailPage.kt` | 193 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterPage.kt` | 449 |
| `app/src/main/java/me/rerere/rikkahub/ui/pages/character/CharacterPresencePage.kt` | 236 |
| `app/src/main/res/values-zh-rTW/strings.xml` | 2955 |
| `app/src/main/res/values-zh/strings.xml` | 2956 |
| `app/src/main/res/values/strings.xml` | 2954 |
| `app/src/test/java/me/rerere/rikkahub/service/FakeConversationStore.kt` | 19 |
| `app/src/test/java/me/rerere/rikkahub/service/character/CharacterPresenceCoreTest.kt` | 115 |
| `app/src/test/java/me/rerere/rikkahub/service/character/PresencePersistenceTest.kt` | 130 |
| `app/src/test/java/me/rerere/rikkahub/service/character/PresenceSchedulingTest.kt` | 136 |
| `docs/f024-phase3-presence-20261208.md` | 80 |
