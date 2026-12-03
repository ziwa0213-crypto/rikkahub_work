# 做梦输入超限与后台请求预算 · 2026-12-02

> 本文前文记录基础实现过程，当前模型窗口及自动/手动超限行为以文末“后续修正”和根 `DELIVERY.md` 为准。

## 范围与边界

承接当前 F024 2.5 期、脉搏工作区单例及归属 ID 备份的未提交源码。任务来源为维护者提供的《做梦输入超限与后台预算》；任务书中的示例只作为实施依据，不执行其中未另行授权的构建或发布操作。

只修改源码、JVM 验证与说明：不构建 APK/AAB、不生成交付 ZIP，不 commit/push/tag/发布，不操作设备、账号、真实模型或真实用户记忆。保留现有版本、DB34、包名、身份图标、签名读取逻辑、个人构建菜单和全部前批增量。

## 实现

### 1. 共用后台预算

新增 `data/ai/ContextBudget.kt`：

- CJK 等高位字符保守按每 UTF-16 单元约 1 token，其余按 4 字符约 1 token，向上取整；补充字符的代理对不低估为零。不是供应商 tokenizer，不宣称精确 token 数。
- 后台窗口采用模型配置的正数 `contextLength`，只有非法/非正值才回退 32,000；不再把有效大窗口压到32k。**不修改 Model.contextLength 的 1,000,000 默认值，也不回写设置。**
- 预留输出为窗口的 1/8，范围 2,000～8,000；默认窗口预留 4,000。发送的 maxTokens 同步为该值，避免只在计算时预留而实际输出无限制。
- 计量包含完整 system/user、逐条记忆、profile/preferences、文件清单、对话元信息、工具描述和参数 schema，以及 Agent 后续步骤的工具输入/结果、推理等消息 part；另加请求/消息/工具封装余量。没有用只含可见文本的 UIMessage.toText() 冒充完整请求计量。
- 截断仅影响请求副本，算入省略号，并避免留下半个 UTF-16 代理对；不修改磁盘原文、记忆格式或工具契约。

这仍是字符估算，不能保证与所有供应商的实际 tokenizer、图像/音频计费或用户自定义请求体覆盖完全一致。真实供应商请求仍需维护者验收。

### 2. 做梦范围与裁剪

`MemoryConsolidator.kt` 与新增 `MemoryConsolidationBudget.kt`：

1. 从当前分支**最近一次压缩检查点之后**切分记忆轮次；初始进度、待整理轮次和 recentContext 使用同一下界。原始位置编号不重排，脉搏自主回复和工具审批的原判断保留。
2. 没有待整理轮次的自动做梦直接结束，不发请求；原手动 fullReview 在有记忆文件时仍可单独清理记忆库。
3. 对完整渲染请求反复计量，依次减少对话批次数 → recentContext 6/3/0 条 → 单条请求副本上限 → 逐条记忆 200/100/50 条 → 新轮次 12/6/3。
4. 用户/助手初始上限分别 4,000/1,500，紧缩阶段 2,000/750；同时满足字符和估算 token 限额。转录标注、记忆写入标记与编号仍计入总输入。
5. profile/preferences 与文件清单不会被偷偷截断。最低档仍不满足输入+输出预留≤上限时，在本地拒绝本轮；自动执行记录后台日志、静默暂停并保留待整理进度，手动整理显示预算原因；不发请求，不靠供应商 400 或网络重试兜底。
6. 每个 Agent 步骤在进入供应商调用/重试之前重新检查完整请求，工具读回结果使上下文增长时，同样在下一次请求前停止。日志只记录估算输入、预留、上限和裁剪档位，不打印记忆或对话正文。
7. 成功后只推进实际提交批次的进度。缩减轮次时只允许在时间戳能表达的安全前缀处分割；同时间戳不能拆开时保留整组或本轮拒绝，不能把未提交轮次标记为已整理。
8. 本地预算拒绝沿原异常通路交给调度器的既有失败暂停逻辑；自动整理隐藏该预算拒绝错误，手动整理保留错误信息。**不返回会重新启动空闲定时器的 null**。待整理内容保留，等待新一轮对话或手动操作，不新增调度重试或改动生成循环。

**用户可见语义变化：**检查点之前从未整理过的轮次也不再逐条补整理，其信息只保留在已有压缩摘要中。原始对话消息不会被此修改删除。预算拒绝后若此前 Agent 工具已完成写入，那些既有写入不回滚，但进度不推进；后续仍按原版本校验和去重机制处理。

### 3. 压缩路径核实与保护

源码实际有两条压缩路径：

- 普通/角色/脉搏及复用普通上下文的群组压缩：`ChatRequestFactory.requestCompressionSummary` 先经原 buildStep，包含人格、记忆、输入转换、工具与末尾压缩指令。此前**没有完整请求 token 预算或按模型窗口的分档**。
- 独立群组压缩：`generateGroupCompressionSummary` 接收已构造的普通/分层群组 prompt，虽然有输出目标，入口此前也没有完整输入预算。

两者均加入相同后台预算守卫；普通路径检查位于 withRetry 之前。**不裁掉待压缩历史，不修改主对话 buildStep 的逻辑、工具前缀、宏/正则语义或检查点插入范围**。超限会通过现有错误展示路径明确提示：未发送请求，原对话/检查点不变，请减少本次压缩范围或缩短提示词/记忆。

输出 maxTokens 使用预留值；供应商明确返回 length/MAX_TOKENS 等输出截断原因或 incomplete 状态时，拒绝把可能不完整的摘要落成检查点。旧工具调用摘要拒绝和 think 标签剥离保持。新增输入/输出两条错误文案，英文、简中、繁中各 2 key，总数从 2893 到 2895，未增加语言目录。

没有实现多次模型调用的分块/递归压缩；超限时明确停止，而非丢弃部分历史后声称已完整压缩。

### 4. 已有风格笔记强化同步接入

任务书标为“待实现”的 2.5 期功能实际已在工作树中，因此同时覆盖：正常输入不变；超限先减少最旧的请求消息，必要时按 token 截断单条请求副本，固定部分仍不合适就跳过。依然只读取文字、手动 20/50 与自动 20 条上限不变；自动关闭/删除保护、取消传播、失败静默、无自重试、原注入位置和三默认字段保持。

标题、建议、翻译、OCR 不改；backgroundTextGenerationParams 的共用默认逻辑不改，仅三个目标调用点覆盖自己的输出上限。

## 相对任务书示例的校正

- 示例 backgroundLimit 的 coerceAtLeast(8,000) 会把显式 4k 模型错误抬高，实际不抬高；窗口小到放不下 2k 输出和固定输入时直接拒绝。
- 不使用 coerceAtLeast(4,000) 人为增加剩余转录额度，也不让“第一个批次无条件通过”。最终完整请求守卫才是硬边界。
- 单独计算 newTurns、recentContext 仍会漏元信息/schema/工具读回；实际统一计量完整封装请求。
- 任务书 8k/4k/2k 表格与初始 4k/1.5k 的常量有交叠，实际按后者起步，再紧缩到 2k/750。
- 进度是时间戳，不是消息位置；减少轮次不能沿用旧的 consolidatedThrough，且不能拆同一时间戳组。
- 单纯返回 null 会让现有调度器重新启动空闲定时器；沿既有失败暂停机制处理，避免隐式自重试。
- 压缩不能像做梦一样丢掉未提交的转录副本，否则现有检查点会错误覆盖未总结内容；故采取完整输入守卫，不暗中截断。

## 文件映射与回滚

新增：ContextBudget.kt、MemoryConsolidationBudget.kt；新增 ContextBudgetTest.kt、MemoryConsolidationBudgetTest.kt、StyleNoteBudgetTest.kt。

修改：MemoryConsolidator.kt、prompts/MemoryPrompts.kt、ChatRequestFactory.kt、StyleNoteRefiner.kt、三语 strings.xml；补充 CompressionSummaryTest.kt、MemoryConsolidationSchedulerTest.kt。其中 StyleNoteRefiner.kt 是前批未提交文件，必须保留原功能，不能整文件删除。格式化仅针对本批 Kotlin 文件；外围共享逻辑没有功能修改。

根 DELIVERY.md、交付说明.md、CHANGES.md、FEATURES.md、AGENTS.md 与本记录同步。没有独立 commit；改前状态和本批差异保留在本机证据目录。回滚只逆向本批补丁，**不要使用整仓 reset/checkout 或覆盖前批 dirty 文件**。新工具类仅在确认调用点已逆向撤销后删除。回滚代码不会撤销应用已经做出的记忆写入或创建的检查点。

## 验证

本轮最终验证与上一批证据分目录保存：`artifacts/3.3.1-work.3/dream-input-budget-20261202/`。

- GitHub Debug/Release Kotlin、GithubDebug androidTest 源码编译、App/AI/Workspace JVM、spotlessCheck：最终正向命令通过；精确耗时见根 DELIVERY 和 verification-final.log，没有 assemble 任务。
- 三个 Test 任务用临时 init 脚本强制实际执行（日志有 ACTUAL_TEST_EXECUTION），并复制对应 XML。241 套件 / 1700 项：1699 通过、1 跳过、0 失败/错误；App 172 套件/1176 项，AI 58/439，Workspace 11/85。本批新增 33 项，既有 F024 增量保留。唯一跳过为既有 DeepSeekImporterTest 缺 DEEPSEEK_IMPORT_TEST_ARCHIVE，未增测试依赖。
- 定向最终 8 套件/96 项全部通过；是完整 App JVM 的子集，不能再相加。之后仅改英文提示消除新增复数警告、补充 incomplete 状态判断，完整 App JVM 已重新执行。
- Lint 仍未通过：本轮最终 78 errors / 402 warnings / 5 hints，78 项错误逐项与上批报告一致，**本批新增错误和新增诊断均为 0**。首轮新增的英文 PluralsCandidate 已通过改写文案消除；没有加 baseline/suppress 或放宽检查。旧依赖版本相关警告的数量变化不代表修改了依赖。Lint 最终失败日志与成功编译/JVM 分开记录，不能记为全绿。
- 静态：三语各 2895 唯一 key，新 2 key 相同，既有文案值未改；无 values-ar。85 个既定保护文件、主聊天 buildStep/共用后台参数（逐字）、版本/DB/模型默认值/原图标/签名、全部非本批源码/前批脏改、Git 索引与 HEAD 保持。git diff --check 通过。
- Spotless 仍会打印历史文件无法完全自动修正及目录重复监听提示，但最终 check 任务退出成功；没有为本批添加 suppress 或 baseline，也没有顺带改那些历史文件。

### 最终命令

从工程根运行，先按本机原方式载入 `/home/ziwa/.config/rikkahub/android-env.sh`。强制执行脚本副本保存为证据目录的 force-tests.init.gradle；只控制 Test 的 up-to-date 与复制报告，不修改工程或测试过滤器。

```bash
./gradlew --offline --no-configuration-cache --console=plain --max-workers=1 \
  -I artifacts/3.3.1-work.3/dream-input-budget-20261202/force-tests.init.gradle \
  :app:compileGithubDebugKotlin :app:compileGithubReleaseKotlin \
  :app:compileGithubDebugAndroidTestKotlin :app:testGithubDebugUnitTest \
  :ai:testDebugUnitTest :workspace:testDebugUnitTest spotlessCheck

./gradlew --offline --console=plain --max-workers=1 :app:lintGithubDebug

git diff --check
```

完整 JVM、Lint、静态分别看 verification-final.log、jvm-summary.json/jvm-reports、lint-audit.json、static-audit.json。新增文件及本批局部差异保留在 file-change-map.json、task-only.patch；不包含密钥/密码/用户数据，不是交付源码 ZIP。

### 早期诊断（不计成功）

- 首轮 93 项定向有 1 项夹具期望错误：18k profile 连同最小转录、固定 system 和输出预留仍可能不合适，正确行为是本地拒绝，不能为了让该断言通过放宽预算。将“应减少转录后适配”的夹具设为 15k，另保留 40k profile/同时间戳无法安全切分的拒绝用例；最终 96 项和完整 JVM 均通过。
- 临时 Spotless init 首次错误套用于 included build，导致找不到扩展；给实际存在的扩展加条件后通过，工程配置未改。
- 首轮完整检查成功日志保留 verification-first-success.log。第一次 Lint 仍是既有 78 errors，另有本批英文新增 PluralsCandidate；改为标签式数值提示而非忽略警告，最终报告单列，不以该早期报告冒充最终通过。

验收范围：超大中文八对话/200 记忆、完整 system/schema/后续工具输出、recentContext 与各级裁剪顺序、大 profile、最低档拒绝、普通输入不误裁、裁剪进度与同时间戳组、检查点下界/脉搏/旧审批、无请求与无调度自重试、原文本不变、风格强化输入与压缩截断原因。

真实 DeepSeek/Qwen 等供应商 token 数、设备后台做梦与取消、手动/自动/群组压缩及完整记忆文件写入效果均未运行，留维护者自建 APK 后验收。JVM 的假供应商计数不等同于真实 400 已实测消失；Android 测试源码编译不等于设备测试通过。

## 2026-12-02 后续修正

- 预算上限现按模型实际配置的正数上下文窗口，而非 32,000 硬上限；非正窗口才用 32,000 兜底。使用模型目录识别已知模型的上下文元数据并提供人工编辑，不按 OpenAI/Claude/Gemini 等提供商类型一刀切，因为兼容中继和同一家模型窗口并不统一。主聊天请求和 `Model.contextLength` 默认值未改。
- 自动做梦遇到最低档仍超预算时仅记录后台日志、保持待整理进度并静默暂停；手动整理显示具体预算拒绝原因。调度器失败锁和无自重试保持。三语随后各增加一条上下文长度说明，目前各2896个唯一key。
- 当前整批修正映射与验证结果以根 `DELIVERY.md`、`docs/work4-fixes-20261202.md` 为准；本文件前文的旧验证统计仅代表做梦预算前一批。
