# 开发进度 / Development Status

> 最后更新：**2026-12-03**
> 当前发布：**`3.3.1-work.3`**（versionCode **212**，2026-12-01）。
> 正在开发：`3.3.1-work.4` / **213** —— 2.5 期自我强化 + 一批角色修正，构建与真机验收中。
> 功能说明见 [README.md](./README.md)，版本变更见 GitHub Releases。本文件不把编译与 JVM 测试当成真机通过。

---

## 0. 一句话状态

**`3.3.1-work.3`（212）已发布**：角色板块转正，接入酒馆角色卡、世界书、正则与宏；更换正式签名。

- 版本号：`3.3.1-work.3` / versionCode **212**
- 数据库：**34**（只升不降）
- 包名：`me.rerere.rikkahub.plus`
- 正在开发：`3.3.1-work.4` / **213** —— 2.5 期自我强化（`character_style_note`、提炼候选、回滚）、默认角色启动落点、详情页页签状态、角色记忆回归文件式、做梦上下文预算
- 发版方式：小步发版，功能完成一批就发一版

> ⚠️ `3.3.1-work.3` 更换了正式签名：从更早版本升级不能覆盖安装，需要备份 → 卸载 → 安装 → 恢复，工作区 rootfs 需重装。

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

## 2. 3.3.1 这一轮（210 ~ 213）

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

### 2.6 2.5 期自我强化与修正 ｜ 开发中（213）

- **自我强化**（`docs/50`）：`character_style_note` 工具，角色察觉风格修正时主动写一条规则；「从这段对话提炼」产出候选，逐条采纳 / 编辑 / 拒绝；保留上一版 `rules` 快照，可一键回滚；`refineEveryTurns` 控制自动提炼间隔
- **默认角色模式启动**：有有效角色时进入其会话，无选中时进入角色列表
- **页签状态**：角色详情与脉搏设置改用 `rememberSaveable`，返回时保留当前页签
- **角色记忆回归文件式**：角色页只保留「记忆 / 设置」两页签，早期逐条记忆自动并入 `/memory.md`
- **做梦上下文预算**：按模型自身 `contextLength` 计算，去掉 32k 硬上限；带上压缩检查点下界，避免重复整理
- 顺带：备份支持工作区（按归属类型与实体 ID）、脉搏工作区单例、角色创建保存按钮、角色详情设置回滚竞态、androidTest 源码集解阻

---

---

---

## 3. 验证状态

| 项 | 状态 |
|---|---|
| 编译 / JVM 单测 | 213：1182 项，1181 通过、1 跳过、0 失败（Codex 本机执行） |
| APK 构建 | 212 已发布；213 待构建 |
| 三语 key 一致性 | 通过，English / 简中 / 繁中各 **2,896** 条 |
| 数据库 | **34**（只升不降） |
| 完整 Lint | 既有问题未清理，不计入通过项 |
| 真机 / 真实接口 | 212 已装机使用；213 的角色默认启动、页签状态、记忆迁移、做梦预算待真机确认 |

---

## 4. 下一步

1. **发布 `3.3.1-work.4` / 213**：构建 APK → 真机验收 → tag / Release
2. **F024 第三期 · 实时感知**：陪伴感知与主动发起（`docs/49`，设计已定稿）
3. **F024 第四期 · 打电话**：实时语音通话（`docs/47`）
4. **F024 第五期 · 运行时与命理**
5. **下一版的做梦修正**：记忆整理模型有值即直接使用（不要求勾选「工具」）；服务端报超长时自动减半重试；记忆库超出预算时改为清单 + `memory_read` 按需读取

---

## English Summary

**`3.3.1-work.3` (versionCode 212, 2026-12-01) is the current release.**
The database is **34** and cannot be rolled back. This release changed the signing key, so upgrading from an earlier build requires a backup, an uninstall, a fresh install and a restore.

**What this round delivered**

- **Upstream 3.3.1 merged** — every existing fork feature is preserved.
- **Characters promoted** — no longer experimental. First launch asks whether to start in Work or Characters; the choice can be changed in settings, and character data is kept either way.
- **SillyTavern core** — lorebooks now belong to Characters (Work, Groups and Pulse no longer show or inject them); keywords, recursion, probability, groups, budget, sticky and cooldown, isolated per conversation; macro engine and ST regex; V2 / V3 PNG and JSON card import, JSON and PNG export; a four-section card editor, greeting and preset editors, lorebook and regex management.
- **Character settings and transfer** — the character settings page mirrors the assistant page: search, tag filter, cards with avatar, name, memory-file count and up to two tags, drag-to-reorder; deleting a character also removes its conversations; the drawer picker matches the assistant picker.
- **Character memory and signing (`3.3.1-work.3`)** — itemized and file memory with a dream tab; ICU regex fix for outlet braces; first launch converts legacy characters into same-ID work assistants; the release signing key was replaced.
- **Self-reinforcement (in development, 213)** — a `character_style_note` tool, distilling style rules from a conversation with accept / edit / reject, and rollback to the previous snapshot; plus fixes for the default character start, tab state, file-based character memory and the dream context budget.

**Next:** release `3.3.1-work.4` / 213; then phase 3 real-time awareness, phase 4 phone calls, phase 5 runtime and divination. A later dream fix will use a configured memory model without requiring the tool ability, retry with halved batches when the endpoint reports an overflow, and fall back to a file listing plus `memory_read` when the memory store exceeds the budget.
