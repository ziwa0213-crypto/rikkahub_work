# 上游 3.4.0 合并与工作区命令锁

日期：2026-12-14。本文记录源码实施，不是 APK 发布或设备验收证明。

## 范围与基线

- 本地起点：`be020bde73cf899cb04d09fa7bb829ebcc89ab99`。
- 固定上游：`077924ae2cb4057fb8821e741bf5beb6970af5de`（3.4.0），对照上游 3.3.4：`4a05c4087a7a1149b8eb46d74443fac5db606b58`。
- 先完成上游合并的 GitHub Debug 编译和 App/Search JVM，再实施工作区锁。
- 保持维护者当前版号、应用身份、签名读取、个人构建菜单。DB 升到 35；共享依赖按上游更新。
- 不构建 Play、APK、AAB、源码 ZIP；不提交、推送、改 tag 或发布；不操作设备、真实模型或用户数据。

## 合并内容

1. 接入 IM 首页与“我的”页、窄屏返回和宽屏分栏；IM 是独立偏好，不增加第五个 UiMode。
2. 首页只列工作聊天，排除群组、脉搏、现存和已删除角色。我的页面四模式入口及首页头像长按菜单，共用抽屉的模式切换逻辑；从 IM 选择“聊天”也会退出 IM。
3. 启动继续等待本地设置与角色回滚；外部会话/群组/脉搏 Intent 优先，不能被 IM 首页吞掉。新会话可指定工作助手，角色仍经原懒创建路径带上开场白，不预建空数据库记录。
4. 接入会话预览、Kimi 搜索、思考过程文本样式、对话地图手势开关、用量弹层、长代码编辑控件、孤立代理字符修复及媒体供应商更新。
5. 新默认设置隐藏消息模型图标/名称；已保存的显式设置保留。OCR 日志只记录长度，不记录识别正文。
6. 三语在本地资源上追加上游 32 键和 `switch_mode`，各 3017 键。原有键值不被上游覆盖，不恢复其他语言。

## 数据库

- 用本地实体由 KSP 导出 DB35，保留全部 15 张表及工作区归属、记忆等本地字段。
- 对照 DB34，表结构仅 `ConversationEntity` 增加非空 `preview` 列，默认空字符串。
- 注册 34→35 手写迁移；保留本地原迁移链，不引入不适配本地结构的上游 32→33 迁移。
- 上游实际迁移不只是 `ALTER TABLE`，还从每个会话最近至多 8 个节点回填预览。保留这一实现和损坏文本容错，不全量加载长会话。
- 设备上的真实升级、历史数据和全文检索仍待维护者验收。

## 冲突和兼容决策

| 区域 | 实际处理 |
| --- | --- |
| 应用 Gradle | 保留本地整文件；已有 `zh-rCN` 过滤，无需改版号、身份、签名或语言策略 |
| 供应商默认/推荐/默认助手 | 保留本地 `DefaultProviders`、`RecommendedProviders`、`DefaultSettings`，不引入推广位 |
| 更新检查 | 保留本地 `UpdateChecker`、ChatVM 更新状态及 GitHub 发布页；UpdateCard 保留 ChatVM 接口，增加复用同渲染器的 ProfileVM 适配 |
| RouteActivity / ChatPage | 整合 IM 路由和返回，不替换本地异步启动、四模式、群组宿主、角色和脉搏控件、附件与玻璃效果 |
| ChatService | 仅新增可选工作助手参数及相应初始化；保留本地生成、会话写锁、感知三态提交和角色懒创建 |
| 会话仓库 / FTS | 接入预览映射及代理字符容错，保留本地方法与群组过滤 |
| ChatDrawerVM | 共用上游日期分组扩展，调用处保留 owner/脉搏过滤及默认感知会话设置 |
| 消息组件 | 接入思考样式和用量弹层，保留角色、群组、工具标签、审批及错误显示 |
| SearchService | 保留本地 DeepSeek 扩展与 AnySearch、随想，补齐默认工厂并在原顺序后追加 Kimi |
| 依赖目录 | 共享版本随上游；保留本地 Shizuku、裁剪与玻璃组件独有条目，不整文件覆盖丢依赖 |
| ProviderListCompatSerializer | 新序列化库对非法 type 对象抛 IllegalArgumentException；在兼容入口显式验证类型，继续提供 SerializationException，不静默丢配置 |
| Aliyun 旧测试 | 上游默认两个视频模型，旧 `single { VIDEO }` 假设失效；改为逐个测试两模型的请求路径、模型ID、请求头及workspace校验，不删断言 |
| Shizuku socket 测试夹具 | 错误令牌会立即被拒绝；旧夹具继续分段写argv偶发Broken pipe。拒绝用例只发送令牌，其余用例整帧写入，保留拒绝响应和执行次数断言；鉴权产品源码不改 |

完整原始冲突块与逐文件导入决策在证据目录的 `conflicts.json`、`decisions.json`；它们记录合并起点，后续实际决策以本文和最终补丁为准。

## 工作区锁

- 新增按 ID 的 `WorkspaceActivityGate`。同 ID 的读、写、前台命令共享并行；不同 ID 不因长命令互相排队。
- 删除与 rootfs 安装独占。已有操作结束后才进入；独占排队期间不再放入新的共享操作，防止删除/安装饥饿。
- 独占默认只等许可 30 秒，超时报明确“请先停止”的错误；不强杀已有命令，不把 30 秒套在实际安装/删除过程上。
- 每个 Entry 的引用数包含持有者和等待者；最后一个引用退出才移除，避免新旧 gate 同时保护同一个 ID。条件信号由短 Mutex 保护，不忙等，不手动解锁再加锁。
- 取消和异常均在 NonCancellable 内释放许可/排队计数；父级取消继续传播，不误报为工作区繁忙。
- 进入许可后重新查库；等待期间已被删除的对象不再使用旧快照，也不由迟到的 rename/upsert 复活。
- 保留全局短元数据锁。统一顺序为“ID gate → 全局短锁”，绝不持有全局锁等待 gate。完整性检查与临时目录清理按 ID 进入独占，避免并发安装被误判或临时文件被删；归属变更和 SSH 配置替换也按 ID 保护。
- Shizuku 短文件操作共用 ID 共享许可并复核绑定；shell 桥沿用外层前台命令许可，不嵌套获取，避免独占排队后的自锁。
- 不改 `executeCommand` 签名和任何 WorkspaceBackend 实现/接口；后台任务与交互式终端的完整进程生命周期不在本批重新设计。

## 与任务示例的必要偏差

1. 不自动创建分支、merge commit、修改 index 或推送。只在现有工作树合并源码，遵循维护者让桌面菜单处理交付的约定。
2. 不按附件目标自动改版号；不复制上游 14 表 schema；不丢本地特有依赖。
3. 锁草案的两个独占者可能同时进入；手工 unlock/await/relock 还有取消和 Entry 回收风险，因此采用独占状态复核、代际信号及引用计数。
4. 不原样保留全局锁包住完整性检查/清理循环的写法。长任务移出全局锁后，必须补上每 ID 的保护，才能保持原有生命周期安全。
5. UpdateCard 文件因 Profile 接口适配有差异，但既有 ChatVM 接口、判断和跳转行为不变；没有采用上游 visibleUpdateState 接口。

## 最终验证

- 权威日志 `verify-complete-3.log`：**BUILD SUCCESSFUL，2分8秒，454任务（19执行/435未变）**。
- GitHub Debug/Release Kotlin、GitHub Debug Android测试源码编译在本批实际执行通过；最终复用未变的编译产物。Android测试只编译，未上设备运行。
- 最终13个有测试的模块JVM全部强制重跑：**334套件/2214项，2212通过、2跳过、0失败/错误**。App199套件/1351项（1350过/1跳过）；AI444、MediaGen52、Search46、Workspace86、Common9、Document14（13过/1跳过）、OAuth9、Speech51、Terminal144、UI6、Web1、Material3为1。LiquidGlass为NO-SOURCE，不计通过项。
- 两项跳过为既有的可选真实DeepSeek归档、PDF本地语料未配置；未删测试、未添加跳过注解。App包括新增gate13项、Repository并发6项和原工作区基础10项，均通过。
- 网页 `bun run typecheck`、SpotlessCheck、`git diff --check`通过；三语各3017键，原键值/占位符一致。159保护文件与HEAD逐字节一致，schema仅preview变化，三个角色receiver未导出，HEAD/index保持。
- 保留Kotlin弃用/未使用返回值、Vite sourcemap和大chunk、ChatService格式器3轮不收敛提示；它们未导致最终检查失败，不扩大本批范围重排旧文件。
- 中途 `verify-complete-1.log` 的Aliyun测试失败、`verify-complete-2.log` 的旧socket夹具失败保留，不视为完整成功。第二轮编译任务确实完成，但直到第三轮全部JVM重跑成功才完成本地验收。

### 可复跑命令

在仓库根执行下列实际最终命令。`rerun-jvm.gradle`只强制测试任务重跑、不修改仓库构建配置；两个编译变体均只限GitHub渠道。

```bash
source /home/ziwa/.config/rikkahub/android-env.sh
./gradlew \
  :app:compileGithubDebugKotlin :app:compileGithubReleaseKotlin \
  :app:compileGithubDebugAndroidTestKotlin :app:testGithubDebugUnitTest \
  :ai:testDebugUnitTest :mediagen:testDebugUnitTest :search:testDebugUnitTest \
  :workspace:testDebugUnitTest :common:testDebugUnitTest :document:testDebugUnitTest \
  :oauth:testDebugUnitTest :speech:testDebugUnitTest :terminal:testDebugUnitTest \
  :ui:testDebugUnitTest :web:testDebugUnitTest :liquidglass:testDebugUnitTest \
  :material3:testDebugUnitTest spotlessCheck \
  --init-script artifacts/merge-3.4.0-workspace-lock-20261214/rerun-jvm.gradle \
  --max-workers=4 --no-daemon --console=plain \
  -Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=7890 \
  -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=7890
```

代理参数来自本机配置，其他机器按各自环境调整。全部重新编译可去掉 `--init-script ...` 并加 `--rerun-tasks`，仍不得改为包含Play的通用 `test`/`build`。

### 证据与回滚

证据目录：`artifacts/merge-3.4.0-workspace-lock-20261214/`，含阶段日志、最终 `junit/`、`test-summary.json`、`task-summary.json`、`static-verification.json`、138个修改/新增文件的 `changed-files.tsv`/SHA256、初始快照和冲突决策。

`forward.patch`包含已跟踪与新增文件（含二进制），`rollback.patch`为本批完整反向补丁；两者在当前树上的反向/正向检查均通过。回滚前先备份随后改动，在仓库根运行：

```bash
git apply --check artifacts/merge-3.4.0-workspace-lock-20261214/rollback.patch
# 仅在需要回滚、已备份且上一步通过时执行：
git apply artifacts/merge-3.4.0-workspace-lock-20261214/rollback.patch
```

本批不执行回滚、不提交、不推送；无新commit hash。源码回滚不能撤销已安装设备的数据库迁移，不能把DB34应用直接装到已迁移的DB35数据上。

## 待设备验收

- DB34 覆盖升级到 DB35：启动、工作区归属、角色记忆、长会话、预览、全文检索与损坏文本。
- IM 冷启动、开关、手机/平板分栏、首页过滤、四模式切换、头像长按、外部 Intent、附件与草稿。
- 工作/角色/群组/脉搏的发言、角色开场白与感知；Shizuku 安装/录屏和前台容器桥。
- 工作区 A 长命令期间，A 读写及 B 命令/读写/生命周期正常；A 删除等待、超时提示、安装排队和用户取消。
- Kimi 实际服务请求、媒体供应商、思考样式、音量翻页、长代码输入和 TalkBack。

JVM 和源码编译不能代替以上真机、远程服务及真实数据验收。
