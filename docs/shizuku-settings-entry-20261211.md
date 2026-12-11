# Shizuku 入口移到设置主页 · 2026-12-11

## 本次范围

依据维护者提供的两份入口位置说明，只移动 Shizuku 设置入口，不修改功能实现。沿用本次开始时维护者已设置的源码版本，不执行附件中目标版号的变更。保留之前角色感知/Shizuku 合集及其他未提交改动。

不新增字符串，不改数据库、依赖、签名、图标、工具注册、能力开关或个人构建菜单。不执行 Play/Lint/assemble/APK/AAB/源码 ZIP、提交/推送/tag/发布，也不连接设备或调用真实模型。

## 三处源码修改

1. `app/src/main/java/me/rerere/rikkahub/ui/pages/setting/SettingPreferencesGeneralPage.kt`：删除原条件块和独立 Shizuku 卡片，通用页不再有第二入口。
2. `app/src/main/java/me/rerere/rikkahub/ui/pages/setting/ShizukuPage.kt`：将 `ShizukuSettingsEntry()` 改为 `CardGroupScope.ShizukuSettingsItem(context, openPage)`，只添加分组内一行，复用原图标、标题、状态文案、点击处理与恢复时刷新。
3. `app/src/main/java/me/rerere/rikkahub/ui/pages/setting/SettingPage.kt`：在 `modelServices` 分组末尾、Web 服务器之后调用新分组项，与 Web 服务器共用 `CHAT || ROLE` 条件；GROUP/PULSE 不显示。

任务示例中的 `@Composable CardGroupScope.ShizukuSettingsItem()` 不能直接放进当前 `CardGroup`：当前 `content` 类型为普通 `CardGroupScope.() -> Unit`，不是 Composable lambda。因此保持分组 API 不动，新扩展为普通 DSL 函数，传入现有 Context 和导航回调，把生命周期/状态收集放在 `trailingContent` 的 Composable 内。这样不嵌套 CardGroup、不扩大公共组件改动，也不丢状态刷新。

## 保持原样的行为

- `ShizukuPage` 函数体与本批开始前逐字节相同，能力开关、模式防护与 UI 不变。
- `shizukuStatus()` 与 `openShizuku()` 逐字节相同：未安装沿用原外部安装指引；未授权请求授权；可打开时进入现有 `Screen.Shizuku`。本批没有把未安装/未授权状态绕过为直接进入页面。
- 公共 Bridge、原版/Plus 判断、八项高级工具、容器桥、配额和生成路径没有修改。
- 三语继续各 2984 个唯一 key，资源文件逐字节不变。

## 验证

实际执行（先加载本机Android环境）：

```bash
source /home/ziwa/.config/rikkahub/android-env.sh
./gradlew :app:compileGithubDebugKotlin :app:testGithubDebugUnitTest spotlessCheck \
  --rerun-tasks --no-daemon --console=plain
```

**BUILD SUCCESSFUL in 1m 41s，249项任务全部实际执行。** 本次App GitHub Debug共192套件、1311项测试：1310通过、1跳过、0失败/错误。唯一跳过为DeepSeekImporterTest的真实归档导入案例，缺少仓库既有样本。本批没有新增JVM测试，也没有运行AI/Workspace独立JVM；不将前批1841项统计移用为本次结果。日志保留既有Kotlin弃用/可空File警告与Gradle文件监听提示。

静态检查确认分组顺序、共享模式条件、旧入口零引用、页面/状态/点击函数保持原样，三语资源各2984键且逐字节不变。除三处源码和五份根说明外，本批前已有文件均保持；新增文件仅本实施记录。`git diff --check`、HEAD/index及维护者当前版本文件保持检查通过。

## 验收对应

| 项目 | 源码/离线检查 | 设备验收 |
| --- | --- | --- |
| V1 主页位置与顺序 | 在模型与服务分组中，Web 服务器之后仅一处新调用 | 待确认实际布局及滚动 |
| V2 进入合集页 | 原点击逻辑、Screen.Shizuku 路由保持 | 待确认设备点击与授权后的进入流程 |
| V3 通用页不再有入口 | 已删除；全产品无 ShizukuSettingsEntry 引用 | 待确认通用页布局 |
| V4 仅工作/角色显示 | 与 Web 项共用 CHAT/ROLE 条件，无群组/脉搏注册 | 待切换四模式确认 |
| V5 授权/未安装/未授权状态 | 原状态映射、字符串和恢复刷新保持 | 待用实际安装与授权状态确认 |

JVM 和静态检查不代表手机布局、Binder 权限或真实点击已经验收。

## 证据与回滚

证据位于 `artifacts/shizuku-entry-20261211-6432jq6s/`。`before-state.json` 记录本批开始前 HEAD、index 和全部已跟踪/未忽略文件的 SHA256；`before/` 保存这三份源码与五份根说明的本批前副本。前批 `artifacts/presence-bundle-20261211/` 作为历史证据保留不覆盖。

本批增量补丁相对本批前副本生成，不使用 `git diff HEAD` 混入之前未提交修改；新增实施文档另有补丁。反向应用前先核对当前文件是否有后续编辑并另存工作树，仅在反向检查通过且确认无后续修改时操作；不要使用 reset --hard。回滚不应删除或回退前批合集、维护者版号或其他工作。
