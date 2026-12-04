# 上游 3.3.4 合并记录（2026-12-04）

## 基线与范围

- 基线：`69d317140639bda76355f6febdd66772ecadb5de`（3.3.1-work.4 / 213）。
- 上游：tag `3.3.4`，提交 `4a05c4087a7a1149b8eb46d74443fac5db606b58`。
- 目标：3.3.4-work.1 / versionCode 214；DB34 不变。
- 合并分支：`merge/upstream-3.3.4`。当前仅解决本地源码与合并冲突，不构建 APK/AAB、不生成 ZIP、不推送、打 tag 或发布。

## 冲突处理

| 文件 | 处理 |
|---|---|
| `README.md` | 保留本项目说明和功能介绍，不以纯上游 README 覆盖。 |
| `app/build.gradle.kts` | 采用目标版本号，保留本地签名读取、GitHub/Play flavor、ABI 交付矩阵与语言裁剪设置；没有增加依赖。 |
| `Settings.kt` | 用序列化的 `ChatScrollMode` 替换旧自动滚动字段，默认跟随回复；保留本地玻璃效果及其余显示/业务配置，未知旧键由原 JSON 兼容策略忽略。 |
| `ChatService.kt` | 保留本地角色/群组/脉搏、记忆整理、生成事件和宏变量落盘路径；接入草稿存储、会话删除通知、长任务 OOM 用户提示与执行工具后的周期性检查点落盘。事件检查点通过共享收集器实现，继续沿用本地 DeepSeek 输出守卫和角色/群组消息转换。 |
| `ChatVM.kt` | 接入按会话草稿恢复/保存、分享内容处理与销毁前 flush；将对话初始化、工作模式恢复 ID 和草稿恢复串行，避免草稿保存器先写空内容。分享附件继续经原 ChatAttachmentRouter 按模型能力进入聊天或工作区，避免两条入口重复复制；草稿优先于路由参数。群组仍使用独立 GroupVM 输入管理，隐藏的 ChatVM 不读写群组草稿。保留会话加载状态及“记住压缩保留条数”的本地设置。 |
| `ChatList.kt` | 接入上游滚动锚点、输入法滚动门控、尾消息最小高度与加载行布局；尾消息和空会话共用本地供应商加载动画；滚动索引计入脉搏顶部卡片，切换滚动模式和会话时重新绑定锚点。保留无模型时的快速入门卡、群组/角色/脉搏特定显示。 |
| `ChatPage.kt` | 采用上游滚动锚点和 Incoming Content 草稿优先处理；保留本地角色/群组/脉搏、审批、搜索、输入和液态玻璃承载。普通及群组发送接入同一滚动选择，置顶模式重新生成定位所在轮的用户消息。 |
| `CompressContextDialog.kt` | 确认后将压缩任务交给后台并立即关闭弹窗；保留本地额外提示、群组目标 token 参数、最近消息数量和压缩阈值说明；群组复用原 SessionActivity.Compressing 状态，聊天页可显示后台压缩进度。 |
| `FilesPicker.kt` | 同步异步后台压缩回调的 `Unit` 签名，同时保留群组专属目标 token 与最近消息参数。 |
| 三份 `strings.xml` | 合并本地三语和上游新增文案；移除旧自动滚动两项，增加发送后滚动四项及电池优化三项。每份最终 2,901 个唯一 key。 |
| `tools/i18n/config.yml` | 保留本地三语、模块与源码扫描配置。 |

上游删除的快速入门文件从本地基线恢复，并确认与上游 3.3.1 原文一致，`needsSetup` 与 `QuickStartCard` 列表项保留；支持组件文件也未删除。旧 `enableAutoScroll` 字段与源码引用已清理，老设置中的未知键忽略后采用 `FOLLOW_REPLY` 默认值。实际提供「置顶我的消息 / 跟随回复」两个选项，任务书中“三档”为计数笔误，没有添加第三个虚构选项。任务包明确排除的两张上游赞助商图片未纳入。

## 静态核对

- App 版本号：`3.3.4-work.1` / 214。
- Room DB 版本：34。
- 三语资源 key：`values`、`values-zh`、`values-zh-rTW` 各 2,901 个且无重复。
- `app/src` 中旧 `enableAutoScroll` 引用：0。
- 快速入门卡文件、`needsSetup` 计算与列表项均存在。
- 新草稿存储与滚动锚点文件已纳入；APIMart provider 与上游新增 Gemini/语音测试源码已纳入。
- `git diff --check`：通过。

## 验证

首次编译发现群组调用点缺少新的滚动参数，已补齐；首次格式检查失败后已应用格式修正。最终复查还修正了分享附件双入口、脉搏头项偏移和群组压缩状态，之后完整执行以下命令：

```bash
./gradlew :app:compileGithubDebugKotlin :app:testGithubDebugUnitTest :ai:testDebugUnitTest :mediagen:testDebugUnitTest :speech:testDebugUnitTest spotlessCheck --console=plain
```

结果：**BUILD SUCCESSFUL，3 分 22 秒**；265 tasks（10 executed、255 up-to-date）。编译与 Spotless 通过，未执行 assemble、Lint 或设备测试。编译含已有 deprecated API 等警告，Gradle 有文件监听提示，格式器对 ChatService 有迭代提示，最终检查没有失败。

| 指定测试目录 | 套件 | 测试项 | 失败/错误 | 跳过 | 本次任务状态 |
|---|---:|---:|---:|---:|---|
| `app/build/test-results/testGithubDebugUnitTest` | 175 | 1,204 | 0 | 1 | 实际执行 |
| `ai/build/test-results/testDebugUnitTest` | 59 | 443 | 0 | 0 | UP-TO-DATE |
| `mediagen/build/test-results/testDebugUnitTest` | 8 | 50 | 0 | 0 | UP-TO-DATE |
| `speech/build/test-results/testDebugUnitTest` | 15 | 51 | 0 | 0 | UP-TO-DATE |
| 合计 | 257 | 1,748 | 0 | 1 | 1,747 通过 |

未变更的三个模块由 Gradle 验证现有结果有效；唯一跳过为既有 DeepSeekImporterTest，缺少外部真实归档样本。统计只读取表列 variant 目录，未递归混入历史 App 其他 variant。前面的失败、历史测试或历史安装包不当作本轮成功证据。

新增回归文件：

- `ChatScrollAnchorStateTest.kt`：排队发送等待真实用户消息、忽略通知/压缩点、连续发送跟随滚动、群组多成员及候选回复定位、失效消息不改锚点、同轮长消息高度保留/换轮重置，共 5 项。
- `ChatScrollSettingTest.kt`：旧开关两种取值均回落默认跟随且保留本地显示配置；新滚动设置与玻璃效果序列化往返，共 2 项。

证据目录：`artifacts/3.3.4-work.1/upstream-merge-20261204-114451`。其中 `verification.log`、`verification.exit-code`、`verification-command.txt`、`test-summary.json`、`static-checks.json` 和 `test-results/` 保存本次可复核结果。前批角色做梦三份源码、三份测试与保留 stash 逐字节一致。

当前合并冲突全部解决但尚未提交，原角色做梦 stash 未删除。真实设备上的草稿重启恢复、分享附件路由、输入法与发送锚点、语音、电池优化和后台压缩效果仍待维护者验收。

## 后续上游合并核对

每次合并上游都要复查 `QuickStartCard.kt`、`QuickStartComponents.kt`、`needsSetup` 和列表中的快速入门入口，避免上游再次删除时丢失本地引导；同时复核草稿与原附件路由仅处理一次、脉搏顶部卡片的列表索引，以及群组独立输入和压缩状态。
