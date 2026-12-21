# DeepSeek 内置工具上下文、结果展示与角色通话头像

2026-12-21，依据《下个版本修正》中的三份修正单实施。基线 `400819c548f3d4234682880fe393c7fd917e87fa`，开工时工作树干净，保留维护者原有待机呼吸修正。未改变版本、DB35、依赖、签名、身份图标、个人构建菜单或 Git HEAD/index。

## 上下文与计费用量

内置搜索或阅读链接时，服务端可能把多步推理和临时网页内容累计到本次计费用量里。这个数不能直接代表下轮对话占用的窗口。现在两处数字各有用途：

- **消息用量详情**仍显示真实总输入、总输出及非零缓存，并保留已有的步数、速度和耗时。有 DeepSeek 服务端工具的回复隐藏行内上下文、行内缓存和详情中的上下文条，附一行解释。只有一次客户端请求也能查看计费总量。旧消息没有速度和步数时，底部仍保留用量详情入口。不会把上一条回复的数值显示在这条消息上。
- **压缩入口与回复结束后的检查**取最近可信的助手回复用量，加上之后每个顶层文本片段的估算值。遇到连续搜索、没有用量的旧回复或末尾待发送的用户消息，逐条回溯，最多到最后一个压缩检查点，不计入检查点自身。没有可信请求时只计检查点之后的正文。按原 `heuristicTokens` 计算，不计思考、工具输出和临时网页。合计用 Long，结果上限为 Int.MAX_VALUE。这是估算，不是供应商的精确分词。
- **压缩边界**还核对时间。检查点可能插在保留的旧消息之前，旧回复即使排在检查点右边，也不能把压缩前的巨大用量带回来。若更新的检查点已取代最后回复，仍返回未知。检查点和搜索回复同一时刻且检查点排在其后，也不沿用过期信息。
- **中途检查**继续调用 `message.contextTokens()`，遇到这类消息返回 null，原阈值函数直接返回 false。结束时走会话估算，足量仍会触发。普通回复继续用 `lastUsage ?: usage` 的输入加输出。群组仅排除不可信请求，保留原有输入加缓存及文本回退逻辑。
- 检测只认 `ServerToolMetadata.protocol == DEEPSEEK_CHAT_COMPLETIONS`，不按模型名猜测。本地工具、其他协议、用量写入与解析、后台预算、自动压缩设置及阈值都未改动。

## 搜索结果与头像

- 工具名仅在思考步骤和生成中摘要映射。服务端仍收到 `deepseek_web_search` 和 `deepseek_read_url`，本地显示 `ds_search_web` 和 `ds_scrape_web`。请求定义、服务端调用记录、签名和回传不变，通用 `search_web`、`scrape_web` 继续使用原有渲染。
- 只从返回内容提取来源标题、最多三行摘要、地址及网页标题和地址。缺标题时用地址代替，避免重复显示。只允许可解析的 HTTP/HTTPS 地址点击跳转。不展示查询词、结果计数或完整搜索预览。无可展示结果不提供空展开项，只有错误时仍能查看错误信息。
- 通话统一使用 `UIAvatar`。默认头像使用按名字生成的双色渐变，不再绘制名字首字。保留图片、表情、头像下方名字、220dp 圆形裁剪与 232dp 光晕。未静音待机仍呼吸且不显示光晕，按住录音保留光晕，说话跟随振幅，思考轻微脉动。共用头像、通话控制器、审批和语音处理未变。

## 文件清单

产品源码（7）：
- `ai/src/main/java/me/rerere/ai/ui/Message.kt`
- `app/src/main/java/me/rerere/rikkahub/data/model/ContextUsage.kt`
- `app/src/main/java/me/rerere/rikkahub/data/model/Conversation.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/message/ChatMessageCot.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/message/ChatMessageNerdLine.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/components/message/ChatMessageTools.kt`
- `app/src/main/java/me/rerere/rikkahub/ui/pages/chat/VoiceCallOverlay.kt`

资源（3），仅新增 `chat_message_usage_context_server_tool`：
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-zh/strings.xml`
- `app/src/main/res/values-zh-rTW/strings.xml`

测试（4），新增 18 个用例：
- `app/src/test/java/me/rerere/rikkahub/data/model/ConversationContextTokensTest.kt`（扩展，5 项）
- `ai/src/test/java/me/rerere/ai/ui/MessageContextTokensTest.kt`（新增，4 项）
- `app/src/test/java/me/rerere/rikkahub/ui/components/message/ChatMessageNerdLineTest.kt`（新增，3 项）
- `app/src/test/java/me/rerere/rikkahub/ui/components/message/ChatMessageToolsTest.kt`（新增，6 项）

台账与说明（6）：`AGENTS.md`、`CHANGES.md`、`FEATURES.md`、`DELIVERY.md`、`交付说明.md` 和本文。

## 离线验证

本机证据目录为 `artifacts/ds-usage-call-20261221/`。测试任务通过临时初始化脚本强制重跑，无新增项目依赖或编译选项。App 只验证 GitHub 变体，其他库运行各自 Debug JVM 任务。LiquidGlass 没有 JVM 测试源码。

- `verify-complete-01.log` 用时 3 分 11 秒，GitHub Debug 和 Release 的 Kotlin 编译实际执行并通过，完成首轮全模块测试和 Spotless 检查。
- 增加仅在收流时返回签名工具快照的测试后，只有 AI 测试文件内容发生变化。最终 `verify-complete-02.log` 为 **BUILD SUCCESSFUL**，用时 1 分 47 秒，443 个任务中 20 个执行、423 个未变。沿用上一轮未变的产品编译结果，重新编译 AI 测试，13 个 JVM 测试任务全部重新执行，SpotlessCheck 通过。
- 最终结果来自 `junit-final/` 的 XML，逐一核验落在最终验证时间范围内。完整统计见 `junit-summary.json`。未叠加早期定向测试或第一次全量结果。

| 范围 | 套件 | 测试 | 通过 | 跳过 | 失败或错误 |
| --- | ---: | ---: | ---: | ---: | ---: |
| App GitHub Debug | 210 | 1435 | 1434 | 1 | 0 |
| AI | 60 | 455 | 455 | 0 | 0 |
| 其余 11 个模块 | 78 | 423 | 422 | 1 | 0 |
| 合计 | 348 | 2313 | 2311 | 2 | 0 |

两个既有用例因缺外部输入跳过，分别为 `DeepSeekImporterTest` 的真实归档测试和 `PdfCorpusTest.extractCorpus`。没有补造样本或关闭测试。最终 8 个相关套件的 59 项均通过，含本批新增 18 项。重点如下：

1. 两轮搜索各有 12 次工具调用，计费输入各 170 万。可信基数 7600 加后续正文 7 得 7607，低于示例阈值 80 万。另测 799999 加 1 仍能达到阈值。覆盖了普通回复恢复、连续搜索、检查点前旧用量、无基数、仅顶层文本、群组及上限保护。这里验证的是传入阈值的数值与原调用路径，未运行真实的自动压缩任务。
2. 用模拟流事件经过项目的 `ChatCompletionsStreamDecoder` 和 `StreamChunkHandler`，确认仅在最终快照收到的工具带有协议及签名，输入、输出、缓存未丢失，单条上下文为 null。覆盖序列化往返、其他协议、无效元数据和本地同名工具。原有 12 项 DeepSeek 请求与回传测试全过。
3. 验证用量数据、显示名、来源摘要、缺标题、异常结构、错误保留和地址限制。静态校验确认通话文件仅删掉默认头像文字分支、额外渐变及其导入，保留待机呼吸和光晕条件。

首次格式检查指出三处文件需整理。临时格式脚本首次错误地在 build-logic 中寻找 Spotless 任务，修正后仅对这三份文件执行格式化。部分原有压缩文案组装代码仅调整了换行和大括号。保留仓库已有的弃用及未使用值警告。静态助手最初将 ContextUsage.kt 按文件名后缀误归为受保护的 Usage.kt，已改为按完整文件名核对。

三份 strings 各 3048 个唯一键，旧内容逐字节保留，键集合与格式参数一致。1492 份源码、资源及构建输入的哈希在最终验证前后保持一致。2022 份已跟踪普通文件中 2006 份未改，16 份修改，另有 4 份新增文件。两处符号链接保持。详见 `static-final.json`、`verify-inputs-02.sha256`、`protected.sha256` 和 `static-final.sha256`。

本机 `forward.patch` 和 `rollback.patch` 仅包含上述 20 份文件。隔离目录从基线往返应用并比对原始字节，工作区只做回滚可用性检查。操作说明在 `FEATURES.md`。未构建安装包或源码压缩包，未运行 Play、Lint、设备或真实模型，未提交、推送、打标签或发布。

## 待维护者真机核对

1. 选 DeepSeek 模型搜索，连续调用搜索和阅读链接。核对生成中摘要、展开的标题、三行摘要、链接跳转和错误内容。复查本地搜索原显示及其他供应商的工具。
2. 对比这条消息的计费详情、压缩入口数字和圆环。低于阈值应不提前压缩，普通回复后恢复常规上下文读数。群组、压缩后保留近期消息和旧消息缺耗时的情况各复查一次。
3. 分别用默认、图片和表情头像进入通话。确认头像内无额外名字，名字保留在下方。核对待机呼吸无光晕、按住时光晕、静音、思考与播放时动画。
