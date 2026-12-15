# 开发进度 / Development Status

> 最后更新：**2026-12-15**
> 最新版本与下载见 [Releases](https://github.com/ziwa0213-crypto/rikkahub_work/releases/latest)。
> 本文件不写当前版本号；最近一轮的内容见下文。
> 功能说明见 [README.md](./README.md)，版本变更见 GitHub Releases。本文件不把编译与 JVM 测试当成真机通过。

---

## 0. 一句话状态

**最近一轮已完成**：合并上游 3.4.0；IM 模式（覆盖四种模式）；工作区命令锁；做梦升级（压缩后整理、卷宗/大纲、实体盘点、群聊做梦）；角色语音通话（第四期，实验性）。

- 数据库：**35**（只升不降）
- 包名：`me.rerere.rikkahub.plus`
- 发版方式：小步发版，功能完成一批就发一版

> ⚠️ 本 fork 更换过正式签名：从更早版本升级不能覆盖安装，需要备份 → 卸载 → 安装 → 恢复，工作区 rootfs 需重装。

---

## 1. 此前版本（3.3.0 这一轮）

> §1.1~§1.6 属于 `3.3.0-work.1` / `3.3.0-work.2`；§1.7 属于 `3.3.0-work.3`。

### 1.1 合并上游 3.3.0 ｜ 已完成

| 变化 | 说明 |
|---|---|
| DeepSeek 语音 | 语音识别与合成本地接入，可直接对话 |
| DeepSeek 记录导入 | 可把 DeepSeek 当前分支的聊天记录导进来 |
| 气泡分段 | 助手回复按段落拆成一个气泡一段 |
| 工作区共享存储 | 外部存储挂载到工作区 |
| Vertex Interactions | 服务账号支持新的 Google 接口形态 |
| 安全模式 | 清理超大设置数据，避免设置撑爆 |
| 连接测试弹窗 | 供应商连通性测试结果集中展示 |
| Phone Use | 跟进上游：后台生成期间用悬浮窗保持亮屏；微信加入禁止操作列表 |

合并时保留本 fork 的全部既有能力（F004 审批、F007 reasoning 回传、F009 网页版边界、F012 群组、F013 浏览器、F015 脉搏、F017 工作区、F019 闹钟）。

### 1.2 DeepSeek 官方工具与客户端元信息 ｜ 已完成

DeepSeek 的 Chat Completions 支持在请求里声明服务端工具：

- **联网搜索**与**读取网页**由服务端执行，把结果、来源链接和引用一起返回，客户端不需要额外跑一轮工具；执行状态、结果卡片、失败原因都会显示
- 服务端工具调用与签名会被保存，并在后续轮次回传，多轮工具调用不会断链
- 同一个开关下开思考模式，就是「边推理边搜」
- 工具列表里新增独立的「读取网页」开关；搜索不新增开关，复用原有的「启动模型内置搜索」

**客户端元信息**是把日期、星期、界面语言、运行平台告诉模型。做法上分两条路径：

- DeepSeek 的 Chat Completions → 逐条附在该条用户消息之前，日期取这条消息自己的时间
- 其余协议（包括 DeepSeek 的 Responses / Messages）→ 拼一行进系统提示

`location` 留空，不申请定位权限；`platform` 固定 `App`。新建助手与脉搏默认开启，已有配置保留原选择，群组继续用自身工具配置。

### 1.3 工作区文件预览 ｜ 已完成（HTML 部分回退）

- **Markdown**：默认显示渲染效果，可切回源码；相对图片按当前文档所在目录解析，FILES 与 LINUX 两个区域都支持；外链图片沿用原有行为
- **HTML / SVG**：维持原有的网页预览方式，同目录的图片 / CSS / JS 不再自动映射
- FILES 保持可编辑保存，LINUX 保持只读及原有的 512 KiB 读取保护；超过 1 MiB 的文件只查看源码，不渲染（HTML / SVG 不套用这个阈值）

**中间走过一次弯路，值得记下来。** 最初给 HTML 做了一个资源拦截器，想让 HTML 也能加载同目录图片和样式，顺带把网络加载关掉。实机上直接失败：`net::ERR_HTTP_RESPONSE_CODE_FAILURE`。原因有两层叠加——把网络加载关掉之后，`loadDataWithBaseURL` 的 `data:` 主文档一起被拦；而拦截器又对所有请求返回内容，主文档本身也被替换成了 404。

结论是整体回退 HTML / SVG 那部分，只保留 Markdown。删掉了三个拦截器文件，`WebViewState.requestInterceptor` 留作空扩展点。**教训：WebView 的主文档与子资源不是同一类请求，拦截器不能一刀切。**

### 1.4 工作区上传与附件 ｜ 已完成

视频、压缩包和其他二进制文件不再编码进请求体：

- 上传到工作区的 `FILES/uploads/日期/` 目录，保留原文件名，同名加后缀
- 单文件上限 2 GiB；超过 200 MiB 显示进度并可取消；失败会清理残片
- 消息里显示名称与大小，可打开文件或复制路径；模型拿到的是路径和元信息，不读二进制全文
- 未绑定工作区时提示绑定，并保留已输入的文字草稿
- 文件随工作区保存，不纳入聊天附件备份

### 1.5 群组与兼容调整 ｜ 已完成

- 群组自动压缩统一改用全局开关与阈值，移除群组里重复的那套自动提醒与配置；手动压缩、分层摘要与提示词编辑保留
- 数据库升级到 **34**，保留本分支的记忆表、工作区归属等结构
- 继续保留 DeepSeek 网页版、群组、脉搏、Rootfs、玻璃界面等既有功能
- 继续只保留英文、简体中文、繁体中文

### 1.6 本地 AI 模型 ｜ 已移除

在手机上跑 GGUF（llama.cpp）这条路完整走过一遍，最后决定终止：

- **CPU**：能出字，但只有个位数 token/s，达不到日常可用
- **GPU**：开启 Vulkan 后部分机型在提交阶段就被驱动回收（`ErrorDeviceLost`），一个字都产不出来
- **模型质量**：低参数量化模型在理解、工具调用和长上下文上的表现，跟云端 API 差了不止一档

`3.3.0-work.2` 起正式移除：本地模型供应商、`llama-cpp` 推理模块、CPU / Vulkan 后端、模型加载与卸载通知、GPU 与内存融合开关、本地提示预算，以及相关界面与专用文案。

**旧数据怎么处理**：本地模型在设置数据里是一个供应商类型，直接删类型会让老用户的设置文件解析失败，连带丢掉 API Key、对话和记忆。所以先加了一层读取过滤——读到已移除的供应商就跳过，其余配置照常保留。助手、群组成员、脉搏里指向本地模型的引用会被清理，全局聊天模型失效时回落到现有模型。

**已下载的 GGUF 文件不自动删除，也不提供清理入口**，但新版不再加载。

### 1.7 三板块界面显隐收尾 ｜ 已完成（`3.3.0-work.3`）

按「工作 / 群组 / 脉搏」三种模式调整界面入口，把与当前模式无关的项目藏起来：

- **侧边栏**：三种模式都不再出现「图像生成」；群组模式隐藏历史记录、媒体创作与 AI 翻译，底部入口换成「组员」与「群组设置」；脉搏模式隐藏「收藏」，底部按钮恢复贴右对齐
- **设置页**：助手只在工作模式显示；组员与群组只在群组模式显示；提供商在脉搏模式隐藏；内置浏览器、语音服务、媒体、Web 服务器只在工作模式显示
- **扩展管理**：快捷消息与提示词只在工作模式显示；工作区在脉搏模式隐藏；技能三种模式都保留
- **输入框**：快捷消息图标只在工作模式且存在快捷消息时显示
- **仓库侧**：补 `CHANGES.md`、`README` / `README_EN` / `DEVELOPMENT` 更新、`.gitignore` 清理

没有改路由、数据模型和数据库（仍为 34）。

---

## 2. 3.3.1 这一轮

### 2.1 合并上游 3.3.1 ｜ 已完成（210）

上游 3.3.1 的功能整体跟进，本 fork 的既有能力全部保留：F004 审批、F007 推理回传、F009 网页版边界、F012 群组、F013 浏览器、F015 脉搏、F017 工作区、F019 闹钟。

### 2.2 角色转正 ｜ 已完成（210）

角色从实验性功能转为常驻板块：

- 首次启动选择「工作」或「角色」作为默认模式，所选板块排在模式条首位；之后可在设置里修改，当前页面不随之切换
- 通知、分享等外部入口保留目标；老用户转移提示在默认选择之后出现
- 角色列表仍可手动转移；旧实验字段保留，以兼容备份
- 关闭实验开关时数据全部保留：角色、角色会话、世界书、各处绑定都不删

### 2.3 酒馆核心 ｜ 已完成（210）

- **世界书归角色**：工作、群组、脉搏不再显示或注入；已有绑定数据保留
- 关键词 / 选择逻辑 / 递归 / 概率 / 分组 / 预算 / 粘性冷却 / 额外角色字段扫描 / outlet，按会话隔离，同一用户轮的工具往返不重复推进轮号
- **宏引擎与 ST 正则**：宏变量支持全局与会话作用域，异步单消费者写回，轮末确认落盘；失败可见，不无限重试
- **角色卡导入导出**：V2 / V3 PNG 或 JSON，内嵌世界书和正则；导出 JSON，有原始 PNG 头像时可导出 PNG 卡；超过 256 KiB 提示降级
- **编辑界面**：角色卡四分区表单、开场白与预设消息、世界书五分区条目编辑器、角色 / 全局正则脚本管理
- 英文 / 简中 / 繁中各新增 121 项资源

### 2.4 角色设置与转移 ｜ 已完成（211）

- 角色设置页参照助手设置页统一：胶囊搜索框、标签筛选、卡片（头像、名称、记忆文件数、最多两个标签）、长按拖拽排序
- 顶栏「世界书」改为「转移助手」，移除正文里重复的模式切换与转移入口
- 删除角色时一并删除该角色会话，失败保留角色并显示错误
- 角色抽屉选择器与助手选择器一致：图标、名称、头像、底部弹层
- 角色转移时，缺失或不可读的源附件不再导致整次失败；「只能复制」会说明具体原因

### 2.5 角色记忆与签名 ｜ 已完成（212）

- 角色记忆改为独立三页签：逐条记忆、文件记忆与做梦；逐条记忆纳入角色请求，转移助手时默认全选
- 修复角色模式发送时 Android ICU 对 outlet 正则花括号的解析失败，发送与生成链路增加可见错误兜底
- 首次启动自动将原角色转为同 ID 工作助手并清空角色列表；人格与既有映射配置保留，记忆及会话不搬不删
- **更换正式签名密钥**：新包无法覆盖旧签名版本，必须先备份、核对，再卸载安装恢复；工作区 rootfs 需重新安装

### 2.6 2.5 期自我强化与修正 ｜ 已完成

- **自我强化**（`docs/50`）：`character_style_note` 工具，角色察觉风格修正时主动写一条规则；「从这段对话提炼」产出候选，逐条采纳 / 编辑 / 拒绝；保留上一版 `rules` 快照，可一键回滚；`refineEveryTurns` 控制自动提炼间隔
- **默认角色模式启动**：有有效角色时进入其会话，无选中时进入角色列表
- **页签状态**：角色详情与脉搏设置改用 `rememberSaveable`，返回时保留当前页签
- **角色记忆回归文件式**：角色页只保留「记忆 / 设置」两页签，早期逐条记忆自动并入 `/memory.md`
- **做梦上下文预算**：按模型自身 `contextLength` 计算，去掉 32k 硬上限；带上压缩检查点下界，避免重复整理
- 顺带：备份支持工作区（按归属类型与实体 ID）、脉搏工作区单例、角色创建保存按钮、角色详情设置回滚竞态、androidTest 源码集解阻

---

---

---

## 3. 3.4.0 这一轮（219 / 220）

### 3.1 合并上游 3.4.0 ｜ 已完成（219）

- 上游新增：IM 首页 / 个人页、会话预览（`preview` 列）、Kimi 搜索、思考过程文本样式（卡片 / 文本）、对话地图手势开关、用量弹层、长代码编辑、异常 Unicode 修复、媒体供应商更新
- 分发渠道拆成 `github` / `play` 两个 flavor，本 fork 只构建 `github`（`assembleGithubRelease`）
- 保留本 fork 全部既有能力：F004 审批、F007 推理回传、F009 网页版、F012 群组、F013 浏览器、F015 脉搏、F017 工作区、F019 闹钟、角色 / 感知 / Shizuku
- 数据库 34 → **35**（仅新增会话 `preview` 列，保留本地全部表和字段）

### 3.2 工作区命令锁 ｜ 已完成（219）

- 新增按工作区的读写门（`WorkspaceActivityGate`）：读写 / 命令用共享许可，同一工作区可并行；删除工作区、安装 rootfs 用独占许可，最多等 30 秒，超时提示先停止命令
- Shizuku 走同一共享许可；`lifecycleMutex` 只留给短元数据操作
- 13 项 gate 回归 + 6 项并发回归

### 3.3 IM 模式修正 + 做梦 / 卷宗 ｜ 已完成（219）

- IM 开关：打开立即生效；切换模式只退出 IM 导航，不再关闭开关；切回工作回到 IM 首页
- 做梦：工作 / 角色 / 群组在上下文压缩完成后异步整理「上次进度 → 本次压缩点」的原文（不含摘要）；8 轮一批；失败最多重试一次，失败不推进水位
- 卷宗：`/chronicle/NNNN.md`，100 KiB/卷，大纲 ≤150 条 / ≤6000 字 / 标题 ≤24 字，按内容分节，满卷续卷；`memory_read(section)` 按节读、`memory_outline` 读大纲；卷目录 + 最新卷大纲常驻注入
- 做梦先盘点人物、地点、组织、事件、约定再逐项落盘；新人物建文件、已有文件更新；群聊按会话隔离自动做梦

### 3.4 220：修复与 IM 全模式 + 角色语音通话（第四期）｜ 已完成

- 超长原文（>8000 码点）不再整批失败：截断 + `offset` + `char_offset` 续读，受本轮预算约束
- 候选扫描：最久未整理优先排序 + 每页 100 条 + 游标回绕；水位只按实际处理原文推进
- 整理提示词：实体 → 文件映射、原话/日期/链接/伏笔、逐项落盘自检；整理结果展示修改/删除路径
- **IM 全模式**：工作 / 角色 / 群组 / 脉搏四种模式都有 IM 首页（按模式过滤会话、角色/群组第二页为轻量列表、新建按模式）；冷启动按保存的当前模式进入
- **角色语音通话（实验性）**：`experimentalVoiceCall` 默认关闭；入口在输入框加号菜单「选择工作区」与「选择工作目录」之间；按住说话 / 松开发送 / 播放中按住打断；静音真停采集；TTS 振幅驱动头像；开场白只播不入库；角色独立音色 / 语速 / 开场白；内置 53 个音色 + 火山（AK/SK）与 ElevenLabs 在线刷新；审批暂停收音，`ask_user` 语音回答
- 测试 1911 项（App 1412 + AI 444 + Speech 55）；三语各 3045 键

---

## 4. 验证状态

| 项 | 状态 |
|---|---|
| 编译 / JVM 单测 | 最近一次：1911 项（App 1412 + AI 444 + Speech 55），1910 通过、1 跳过、0 失败（Codex 本机执行） |
| APK 构建 | 已发布 |
| 三语 key 一致性 | 通过，English / 简中 / 繁中各 **3,045** 条 |
| 数据库 | **35**（只升不降） |
| 完整 Lint | 既有问题未清理，不计入通过项 |
| 真机 / 真实接口 | 已装机使用；角色实时感知、语音通话（录音/回声/音色刷新）、IM 冷启动与双主题布局待真机确认 |

---

## 5. 下一步

1. **F024 第四期 · 打电话**：实时语音通话已发布（实验性）—— 待真机验收（录音 / 外放回声 / 真实音色刷新）
2. **F024 第五期 · 运行时与命理**：三套酒馆运行时、命理与语音（待做）
3. **IM 模式**：冷启动、四模式往返与双主题布局待真机验收
4. **做梦**：真实模型下的分节质量、人物归并、卷宗检索效果待真机验收

---

## English Summary

**See [Releases](https://github.com/ziwa0213-crypto/rikkahub_work/releases/latest) for the latest build.**
The database is **35** and cannot be rolled back. This fork changed its signing key at one point, so upgrading from an earlier build requires a backup, an uninstall, a fresh install and a restore.

**What this round delivered**

- **Upstream 3.3.1 merged** — every existing fork feature is preserved.
- **Characters promoted** — no longer experimental. First launch asks whether to start in Work or Characters; the choice can be changed in settings, and character data is kept either way.
- **SillyTavern core** — lorebooks now belong to Characters (Work, Groups and Pulse no longer show or inject them); keywords, recursion, probability, groups, budget, sticky and cooldown, isolated per conversation; macro engine and ST regex; V2 / V3 PNG and JSON card import, JSON and PNG export; a four-section card editor, greeting and preset editors, lorebook and regex management.
- **Character settings and transfer** — the character settings page mirrors the assistant page: search, tag filter, cards with avatar, name, memory-file count and up to two tags, drag-to-reorder; deleting a character also removes its conversations; the drawer picker matches the assistant picker.
- **Character memory and signing (`3.3.1-work.3`)** — itemized and file memory with a dream tab; ICU regex fix for outlet braces; first launch converts legacy characters into same-ID work assistants; the release signing key was replaced.
- **Self-reinforcement** — a `character_style_note` tool, distilling style rules from a conversation with accept / edit / reject, and rollback to the previous snapshot; plus fixes for the default character start, tab state, file-based character memory and the dream context budget.

**This round (3.4.0)** — upstream 3.4.0 merged (IM home / profile, conversation preview, Kimi search, chain-of-thought styles, conversation-map gesture, usage sheet, long-code editor, surrogate fix); per-workspace command lock (shared reads/commands, exclusive delete / rootfs install with a 30 s wait); IM mode covering all four modes; dreaming upgrade (consolidation after context compression, chronicle files with outlines, entity inventory, group-chat dreaming); and experimental character voice calls (hold to talk, interrupt by holding during playback, real mute, role voice/speed/greeting, 53 built-in voices plus online refresh for Volcengine and ElevenLabs).

**Next:** phase 4 phone calls are released (experimental) and awaiting device verification; phase 5 runtime and divination to do.
