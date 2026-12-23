# Repository Guidelines

## 当前增量：F024 第五期与 DeepSeek Responses（2026-12-22）

- 一次实施主包+补充一，固定花灯e5006f36与Plusa2cab03c。只源码/GitHub编译/JVM/Spotless/说明；版号3.4.0-work.4/224、DB35、依赖/签名/身份、个人菜单、HEAD/index保持。不Play/Lint/assemble/出包、提交/推送/tag、设备/真实模型或账号。
- Responses的web_search_call按kind归一、结束补名；usage/lastUsage、rawCall/签名及强制搜索声明保持。普通搜索商提示为软约束；旧消息上下文可信性/来源摘要/error兼容。
- 四实验开关默认false，关闭不删数据；安全模式等八开关关闭落盘再进入。酒馆另需enableTavernMode。新脚本/插件/命理工具仅普通WORK/ROLE，不进通话/后台压缩/自主轮/GROUP/PULSE。
- Host只绑定当前前台会话，切换/停用解桥清理；变量树有界原子写盘，楼层按node ID投影。世界书事件用真实扫描，不伪造递归。请求hook保数量/角色与工具附件，输出只处理本步新parts防重放。
- 导入脚本/扩展默认停用。写消息/发送先原生确认，tavern_及plugin_走L3。前端卡8节点分页、审批留原生。部分slash与宿主能力不开放，见实现说明。
- 插件dokar单线程/限时限内存，网络白名单空即拒绝、重定向及DNS公有地址复核、外置完整性pin、启停代次与取消。小程序离线无宿主桥，不开放供应商或任意设置注入。
- Node绑定当前工作区及原gate，双架构固定校验，不创建隐藏rootfs。命理算法与模板核对，仅改许可的两桥并加CLI，不自动pip；豆包独立TTS，不改在线音色刷新。
- 360 套件 / 2390 项：2388 通过、2 跳过，0 失败、0 错误；最终verify-complete.log，2248份输入哈希一致；三语各3167键/旧值保持。过程失败及第一次主动中止不当最终成功。
- 实现与证据见docs/f024-phase5-20261222.md、artifacts/f024-phase5-20261222/。正反补丁仅隔离往返验证。尚需手机/真实服务验收；现有备份白名单不覆盖新运行时目录，须保留导入原包。

## 当前增量：DeepSeek 内置工具统计、展示与通话头像（2026-12-21）

- 只对 `DEEPSEEK_CHAT_COMPLETIONS` 的 ServerTool 停用单条上下文读数，usage 和 lastUsage 均保留。会话回溯至最后检查点后的可信助手请求，加之后的顶层正文。检查点前生成、压缩后保留的旧回复不能作为基数。群组跳过这类服务端用量，保留原 prompt + cached 及正文回退。中途/结束阈值和后台预算保持。
- 消息底部和详情不显示不可信上下文，单次请求与旧消息仍可查看实际用量。三语仅加 chat_message_usage_context_server_tool，各 3048 键。仅在思考步骤与进行中摘要把 deepseek_web_search / deepseek_read_url 显示为 ds_search_web / ds_scrape_web。来源可显示摘要，page 不加摘要，无内容无空框。请求、签名、通用搜索保持。
- 通话默认头像去掉首字和额外底色，统一 UIAvatar。下方名字、220dp、待机呼吸、232dp 光晕条件、思考和振幅动画保持，通话控制器不改。
- GitHub Debug/Release Kotlin、13 模块 JVM 和 SpotlessCheck 通过。最终 348 套件 2313 项，2311 通过、2 缺外部样本跳过，新增 18 项全过。1492 份验证输入哈希一致。版号、DB35、身份签名、依赖、个人菜单、HEAD/index 保持。不 Play/Lint/assemble/出包、不提交/推送/tag、不操作设备或真实账号。
- 说明和待验清单见 `docs/deepseek-context-and-call-20261221.md`。本机证据 `artifacts/ds-usage-call-20261221/`，以 verify-complete-02.log 和 junit-summary.json 为准。

## 当前增量：通话按住说话与前台命令并行（2026-12-18）

- 本批覆盖旧通话自动回听/自动打断口径。仅按住开启ASR，松开先停采集再等完整转写，服务端提前断句不自动发送；移出/取消不发送。进通话、开场白/回复播完、恢复静音均待机。播放中按下先递增代次、停TTS并等待退出，再录音；静音时仅停播，旧播放完成与失败均校验代次。
- `VoiceCallState` 单独加idle/holding，不改输入框语音条/共享VoicePhase。普通审批停麦，ask_user播完问题等按住回答，沿用原answers和审批；挂断不取消已经排队的普通轮。静音立即释放采集，Mic01/MicOff01从依赖核实，54dp主题按钮，禁用为errorContainer；三语各新增2键，旧值不变，各3047键。
- `Tool`末尾追加默认false的runInParallel，仅前台workspace_shell标记。AgentLoop只并行连续段，子协程只返回Channel结果，原Flow协程按完成顺序更新对应toolCallId；不跨顺序工具凑批，保留原整批审批、异常输出、取消及已发布结果。RootfsPatcher只加Synchronized和格式导入排序，函数体、Repository/ActivityGate/后台及原生进程逻辑不变。
- 维护者版号、DB35、依赖/签名/身份图标/个人菜单、HEAD/index保持。只GitHub编译、JVM、格式和文档；不Play/Lint/assemble/APK/AAB/ZIP、提交/推送/tag、设备/真实模型或账号。
- 最终verify-final.log：GitHub Debug/Release Kotlin、完整App/AI/Speech/Workspace JVM与SpotlessCheck全部通过，5分55秒、399任务（32执行/367未变）；296套件/2013项（2012过、1缺既有归档样本跳过），零失败。四个JVM任务均强制执行，1489份验证输入hash前后一致；2022开工快照中2002未变、20修改、1新增文档。过程格式快捷入口失败不当成功；最终证据、JUnit及隔离往返验证的正反补丁见artifacts/220-ptt-parallel-20261218/，实现与真机待验见docs/220-ptt-parallel-20261218.md。

## 当前增量：220修复、IM全模式与F024第四期（2026-12-15）

- 本批优先于219旧口径：非脉搏原文批次8轮；角色/群组超8000码点不整批拒绝，保留原文并用conversation_read同时带offset/char_offset续读；预算不足不越水位。候选100条、水位旧者优先、内存分页回绕；禁止抬到会话updateAt。脉搏旧7天/50候选路径不变。
- IM覆盖四模式，开关开启保留当前模式、关闭复用对应经典入口；冷启动只读保存的uiMode，不以launchMode替代；角色/群组轻量列表，脉搏单tab。原四模式页面保留。
- experimentalVoiceCall默认false；仅真实ROLE入口。独立ASR/TTS控制器，六ASR真停采集，HTTP先本地判停再等最终文本；通话轮通过内存队列标志保留到审批后结算，不入Room。F004审批规则不降级，ask_user仍走原answers结构。角色音色/语速/仅播开场白四字段默认兼容。
- 火山ListSpeakers用独立默认空AK/SK，固定官方OpenAPI，HMAC-SHA256和分页；不复用合成APIKey。元数据客户端继承代理但移除请求记录、头日志、Content-Type改写与重定向，防凭证泄露/签名失效。内置53音色，另接ElevenLabs；无接口的保留手填。
- 维护者版号3.4.0-work.1/219、DB35、依赖/签名/身份图标/个人菜单、HEAD/index保持。只GitHub编译、JVM、格式和文档；不Play/Lint/assemble/APK/AAB/ZIP、提交/推送/tag、设备/真实模型或账号。
- 最终GitHub Debug/Release Kotlin、完整App/AI/Speech JVM及SpotlessCheck通过：verify-final.log，3分21秒、394任务（19执行/375未变）；284套件/1911项（1910通过、1缺既有归档样本跳过），零失败/错误。三个JVM任务均强制重新执行，1486份代码/资源输入验证前后hash一致。三语各3045键（+24）；2001份快照中1954份未变、47份修改、22份新增；106保护文件及HEAD/index保持。证据、JUnit、hash和正反补丁见artifacts/220-phase4-20261215/，补丁隔离往返应用校验通过、未对当前源码回滚；细节见docs/220-phase4-implementation-20261215.md。真实ASR/TTS/外放误打断率、主题布局、网络认证仍待维护者实测。

## 当前增量：219收尾与内容分节卷宗（2026-12-14）

- 在前批dirty之上实施IM两处修正和工作/角色/群组做梦；维护者版号3.4.0-work.1/219、DB35保持。只GitHub源码编译/JVM/格式/说明，不Play/Lint/assemble/APK/AAB/ZIP、提交/推送/tag/设备或真实模型；个人菜单不动。
- IM开关用回调值，开启先落工作模式再清栈回首页；离开IM不关闭偏好，返回工作且偏好开则回首页，覆盖前批“选择当前CHAT退出IM”的旧口径。
- 非脉搏按水位到压缩边界的原文分批，排checkpoint/synthetic、最多12轮，不拆同时间戳组或越未完成轮。midTurn延后到整轮完成，旧触发保留，压缩积压接续；新边界不被旧完成清掉。普通失败最多一次重试，取消/预算不足不重试、不推进。已有水位不重置，不擅自重做旧版已标记历史。
- 角色/群组原文≤8000码点不裁，超长拒绝；摘要4000、recent1500。工作保留实际既有4000/1500/500及预算降级（任务包所写1500为旧值）。群组沿用grp:groupId:conversationId，查询同时核验assistant和conversation，脉搏不启用新范围/提示词/重试。
- 卷宗100KiB，普通记忆48KiB；合法完整片段append原子保旧文、编号和大纲，满卷自动下一卷。标题≤24码点、大纲≤150条/6000码点、标题编号顺序一致；按内容/事件/阶段分节，短回应合并。三提示词加入实体盘点/必须更新与落盘自检，工作保留stated和安全边界。
- memory_read兼容path但卷宗必须section，memory_outline仅大纲/版本/元数据，冲突不返回整卷；目录+最新大纲注入，全文只留profile/preferences。查旧卷先outline再section，网页只读白名单增加outline，未放宽写权限。
- 最终GitHub Debug/Release Kotlin编译、完整App JVM与SpotlessCheck通过：verify-final.log，1分56秒，389任务（14执行/375未变）；App 201套件/1380项（1379过/1缺既有真实归档样本跳过），AI 59套件/444项全过、最终复用同批11分21秒全量rerun的结果，0失败/错误。本批新增29项App回归，三语各3021键（各+4）；1994份开始前快照中1967份未变，27份修改并新增6份，HEAD/index保持。仅本批正向/回滚补丁、JUnit与hash见artifacts/219-finish-20261214/；语义分节/真实50轮记忆质量和设备后台仍待维护者验收。

## 当前增量：上游 3.4.0 与工作区命令锁（2026-12-14）

- 按任务包先合并固定上游 `077924ae2cb4057fb8821e741bf5beb6970af5de`，再实施工作区锁；本地起点 `be020bde73cf899cb04d09fa7bb829ebcc89ab99`。源码合并不建立 MERGE_HEAD、不改 HEAD/index，不自动提交/推送/tag/发布。维护者版号保持，DB35 与上游依赖更新是本批明确范围；仅 GitHub 编译/JVM/格式，不 Play/Lint/assemble/APK/AAB/ZIP/设备或真实模型。
- IM 是独立偏好，不新增第五个 UiMode；设置加载/角色迁移/外部 Intent 优先级保留。首页过滤群组、脉搏、现存及已删除角色；Profile 与头像长按复用四模式切换，选择当前 CHAT 也必须退出 IM。工作模式显式助手初始化兼容原角色开场白懒创建。
- DefaultProviders、RecommendedProviders、DefaultSettings、UpdateChecker 保留本地，电量占位符保兼容。UpdateCard 保留 ChatVM 接口与原 GitHub 发布页行为，个人页仅新增同渲染的 ProfileVM 适配。不吸收推广供应商。依赖共享版本跟上游，保留本地 Shizuku/裁剪/玻璃所必需的独有目录项。
- DB35 必须由本地 15 表结构导出，仅新增 conversationentity.preview；不能直接复制上游 14 表 schema。三语以本地为基底追加上游 32 键及 switch_mode，其余语言不恢复。
- 工作区 gate 已实施：同 ID 共享并行，删除/安装独占且优先于后来共享请求；只对许可等待设 30 秒超时，不强杀命令、不限制操作正文。短 Mutex 保护引用计数和代际信号，持有者与等待者全部退出才回收 Entry，取消在 NonCancellable 内清理。全局短锁仍保留，统一 gate→全局锁，不持全局锁等 gate；进许可后重新查库，防迟到操作复活已删对象。Shizuku 短传输共用许可，前台 shell 继承外层许可、不嵌套；后台/交互终端完整进程生命周期不在本批扩展。
- 最终 `verify-complete-3.log` 为 **BUILD SUCCESSFUL，2分8秒，454任务（19执行/435未变）**；13个有测试的模块全部 JVM 强制重跑，334套件/2214项（2212过、2缺既有语料跳过），0失败/错误。App 199套件/1351项；新增 gate13项、Repository并发6项通过。GitHub Debug/Release及Android测试源码编译在本批实际完成，最终复用未变编译产物；LiquidGlass无JVM源码，不计通过项。网页类型检查和SpotlessCheck通过；没有执行Play/Lint/assemble。
- 中途修正旧Aliyun测试“唯一视频模型”假设，覆盖上游两个视频模型；修正旧Shizuku socket夹具在错误令牌被拒绝后继续写参数的时序竞争，鉴权实现未改。最终两项跳过是DeepSeek真实归档与PDF语料未提供，不删测试、不填造样本。保留既有Kotlin弃用/未使用值、Vite sourcemap/chunk大小及ChatService格式器非收敛提示，不把中途失败日志视为成功。
- 三语各3017键、原键值不变，159保护文件与HEAD逐字节一致；DB35仅加preview，三receiver未导出，HEAD/index保持。实现、冲突/偏差、待设备验收见 `docs/upstream-3.4.0-and-workspace-lock-20261214.md`；证据、最终JUnit、清单/hash及双向检查通过的完整补丁见 `artifacts/merge-3.4.0-workspace-lock-20261214/`。未提交/推送、无新commit；实际DB升级、UI、Shizuku/PRoot与远程服务仍需维护者验收。

## 当前增量：Shizuku 入口移到设置主页（2026-12-11）

- 只改三处入口源码：SettingPreferencesGeneralPage删除原独立卡片；SettingPage在模型与服务分组Web服务器之后、同一CHAT/ROLE条件内加Shizuku；ShizukuPage改为CardGroupScope.ShizukuSettingsItem(context, openPage)。GROUP/PULSE隐藏，不改能力/工具/权限行为，不新增字符串。
- 当前CardGroup.content为非Composable DSL，不能直接照任务示例调用Composable扩展；使用普通分组扩展，状态收集/LifecycleResumeEffect/key放trailingContent内，Context和导航由调用方传入。ShizukuPage函数体、shizukuStatus/openShizuku逐字节保持，未安装/未授权时原安装指引/授权请求保留。
- 维护者已设置的版号保持，不按附件目标号自动修改；前批dirty、DB34、依赖/签名/图标/个人菜单及HEAD/index保持。只源码/JVM/格式/说明与GitHub验收，不Play/Lint/assemble/APK/AAB/ZIP、提交/推送/tag/设备/真实模型操作。
- 本次GitHub编译/完整App JVM/SpotlessCheck全量rerun通过，1分41秒、249任务全执行；192套件/1311项（1310通过、1缺既有归档样本跳过），0失败/错误，未新增测试或运行AI/Workspace独立JVM。三语各2984键且文件不变；源码静态检查不代替四模式布局、点击和权限状态真机验收。
- 当前入口位置以本节为准，覆盖前批“通用页顶部”描述。详见docs/shizuku-settings-entry-20261211.md；本次证据、开始前快照与仅本次增量回滚补丁见artifacts/shizuku-entry-20261211-6432jq6s/，不覆盖前批证据。

## 当前增量：角色感知合集与 Shizuku 高级能力（2026-12-11）

- 合并「角色感知-20261209-合集」02～07及「Shizuku高级能力工具-20261210」，01已发布沿用。HEAD `b3b781190b7777a5093644101c622e2f78c0d677`，维护者当前源码 `3.3.4-work.4 / 217`、DB34不改；仅源码/JVM/格式/说明及GitHub验收。版本/构建/ZIP/上传由桌面菜单处理；不Play/Lint/assemble/AAB/ZIP、提交/推送/tag/发布或设备/真实模型操作。
- 本批覆盖旧最小间隔、免打扰硬过滤、检查点默认显示和Shizuku旧优先级：maxGapMinutes默认1440、0不限、上限1440，autoMaxGap默认false；旧minGap只留字段不读。全天分层随机排期，不扣quiet、次数优先不增点；以调整后的前一点钳最大间隔，不保证实际开口间隔。柔性quiet按亮屏起点判断。推荐1440/dailyMax，5次为288；自动使用最新配置差量更新。夜间晨间跨日恢复/启动自愈，息屏延迟原门禁保持。
- 主动消息持久注解presence_initiated，ROLE请求副本幂等加主动前缀，不改库存文本、不伪造user。截图概率默认50，显式工具不抽样；新角色300字/1～3段与自主1～3句限制删除，旧自定义提示/脉搏简洁要求保留。WORK/ROLE压缩提示拆分、两入口共用，midTurn保已做/剩余/下一步。两个本地只读工具presence_now/notifications不依赖总开关，默认开启，presenceToolsMigrated只补旧角色一次；子开关/敏感/白名单保持，自主轮不注册。检查点实验显示默认false。
- presenceConversationId默认null，自主默认>recent>new，busy跳过、owner核验排group/pulse；长按设/取消默认，统一删除清引用。新建/导入/助手转角色不继承。v8生成前used与lastSpokeAt原子提交、同日回滚、取消传播、写锁内数据库三态确认保持，无reserved/attempt表/重启对账；本批不再按minGap拒绝claim。
- Shizuku公共逐能力开关默认全关，优先Shizuku、普通失败回原通道一次、取消不回落，中文输入始终无障碍，跨树索引映射；原版/Plus状态监听。8高级工具只WORK/ROLE普通轮，dumpsys显式L0、其余L3、执行复核；安装卸载共key，secure首批无白名单。APK/录屏仅绑定本地FILES，锁内打开APK流、finally清tmp；结构argv白名单、双管道有界排空、stdin128MiB/timeout240s/取消destroy。
- 前台容器shell独立loopback端口/256bit token/helper，argc+NUL协议有界，动态复核actor/entity/能力，撤权或截断非零，finally关闭；PRoot临时只读挂载+PATH、不写共享rootfs、不嵌套生命周期锁。GROUP/PULSE/自主轮/SSH无桥。PulseShizuku改公共薄封装，Doze新增公共doze开关默认关；不能宣称脉搏完全无变化，PulseRuntime/Scheduler/Inbox三文件保持。
- 最终GitHub编译/App+AI+Workspace JVM/SpotlessCheck全量rerun通过，1分30秒、260任务全执行；263套件/1841项（1840过/1缺既有归档样本跳过），0失败/错误，App相对前批+40、Workspace+1。三语各2984、各+40、集合/占位符一致；94保护文件与HEAD相同、三receiver未导出、HEAD/index保持。最终权威日志verify-complete.log，中途失败不算成功；无本批提交hash。
- 实施/取舍/真机清单见`docs/character-presence-bundle-20261211.md`；根DELIVERY/交付说明/CHANGES/FEATURES同步，证据与文件hash/回滚补丁见`artifacts/presence-bundle-20261211/`。本机socket/sh夹具不代表Binder/PRoot/ROM真机通过；锁屏跨夜、审批、安装录屏、OCR和真实模型仍待维护者验收。

## 当前增量：角色感知参数与调度调整（2026-12-09）

- 在干净 HEAD `4abcc12ec864c5dca6d0e9938c70b6aa6a1e3f0b` 上叠加参数/概率/息屏延迟/全选/免打扰调整，实际源码为维护者设置的 `3.3.4-work.3 / 216`、DB34；本批不改版号。继续仅源码/JVM/格式/说明与 GitHub 验收，版本/构建/ZIP/上传由维护者桌面菜单处理，不 Play/Lint/assemble/AAB/ZIP、提交/推送/tag/发布或设备/真实模型操作。
- PresenceConfig 新增默认100的 hitProbability，主动入口统一在条件满足后、tryClaim之前掷一次骰；0不主动，100条件满足即尝试，未命中不占used。概率不进排期指纹，不重抽每日目标；五个只读感知工具仍可查询，截图抽样保持。
- 次数/截图上限0～1000，间隔0～10080分钟，输入粘贴/非法/溢出静默钳制；后端相同安全边界。activeStart/End字段与旧文案保留，仅停止产品读取/UI展示；按全天减免打扰生成时刻，跨天/两段/夏令时共用同一isQuiet判定。不可同时满足次数与间隔时保留随机安全子集，不退回违反间隔的固定点。
- OFF/LOCKED到点用同一原子更新核对并记录deferredSlotAt，consumed/used不动；解锁连续5分钟后消费，重锁重计，其他主动入口不能提前越过等待。亮屏只scheduleNext重设闹钟，不force重抽；配置/跨日/系统时间强制重排清旧延迟。夜间休眠优先并清延迟；息屏仅有延迟slot时，取消slot/signal/fallback但保留必要夜间检查链，完全无剩余或全关闭仍全取消。
- 三种应用列表全选合并最新配置，全不选清白名单或将内置敏感项禁用并清自定义项；重开列表先清旧加载缓存。三语复用现有概率标签与排期说明，仅全选/全不选各+2，总数各2944、key/占位符一致。PresenceSenseReader仅放宽指定截图上限，不改原schema/OCR/敏感边界。
- 最终GitHub Debug编译/完整App JVM/SpotlessCheck通过，5分22秒，249任务（20执行/229未变）；182套件/1271项（1270通过/1缺既有归档样本跳过），0失败/错误，本批+16。未运行AI独立JVM或Play，不把前批报告计入本批。115保护文件与HEAD相同、Git index/HEAD保持；无本批提交hash。
- 根DELIVERY/交付说明/CHANGES/FEATURES已更新；实现与V1～V14待设备验收见 `docs/character-presence-scheduling-20261209.md`，日志/XML/静态校验/行数与回滚材料见 `artifacts/presence-schedule-20261209-09bzql8n/`。JVM不能代替真机锁屏/厂商后台/OCR/真实模型验收。

## 当前增量：角色感知独立工具、高级选项与自主通知（2026-12-09）

- 承接 F024 第三期并发定稿 v8，只改源码/JVM/格式/说明。实际基线已由维护者设为 `3.3.4-work.2 / 215`，本批未改；后续版本、APK/源码 ZIP/上传由维护者桌面菜单完成。本轮不 assemble/AAB/ZIP、不 commit/push/tag/发布、不操作设备或真实模型/数据，仅 GitHub 验收。
- 普通 ROLE + 感知开启提供五个 L0_READ 工具：now/notifications/media/screen/screenshot。`presenceToolsEnabled` 从请求到工具透传，自主轮传 false 并不加框架感知提示；工作/群组/脉搏原路径不改。原 `presence_now` 字段和字符串类型兼容，新独立工具按应用对象 schema；子功能关闭仅返回不可用。敏感全工具只返回暂停，读取后复核配置。
- 通知限量白名单且相对时间；截图工具显式跳过抽样、共用串行日上限与捕获后外发前复核，成功 OCR 才记独立调用次数，原聚合自动抽样/捕获记数保持。图片仅内存；取消传播。五工具接入 DeepSeek 网页只读白名单，不开放写入。
- 角色详情七 Tab，末项高级选项收记忆/感知/本地工具；独立本地工具路由复用未改的 `AssistantLocalToolContent`，不嵌套滚动，保存仍按 base/target/latest 差量合并。三语各 +2 key，最终各 2,942 唯一 key，集合与占位符一致。
- 临时角色任务过滤悬浮窗，完整注册表保留；自主完成通知统一一次事件，运行时原直接通知移除。Committed 有文本通知、静默无通知、NotCommitted 回滚并失败通知、Unknown 保留配额不通知；只在后台且通知/感知仍开启、非敏感时发送，自主不发 live update。原用户聊天与脉搏、v8 配额和数据库三态提交逻辑保持。
- 最终 GitHub Debug 编译/App JVM、AI JVM、SpotlessCheck：BUILD SUCCESSFUL，1分32秒，255任务（4执行/251未变）；App 181套件/1255项（1254过/1缺归档样本跳过），AI59套件/444项全过，总1699项，0失败/错误，本批+25测试。AI实际执行及产品编译成功在此前本批命令，最终未变复用；未跑 Play/Lint/assemble。证据 `artifacts/presence-tools-20261209-O9mSKW/`，实现与待设备验收 `docs/character-presence-tools-20261209.md`，根DELIVERY/交付说明/CHANGES已更新。
- DB34、签名/身份图标/依赖/个人构建菜单、脉搏三文件、配额存储/调度/会话持久化/助手本地工具组件不改，index tree保持。未提交无本批hash，rollback材料见证据目录。设备权限/OCR外发、模型实际选工具、后台通知点击与UI行为仍待维护者验收。

## 当前工作：F024 第三期角色实时感知（2026-12-08，承接主任务与补充/并发定稿 v8）

- 只改源码、JVM 测试、格式/静态检查和根说明；保留 3.3.4-work.1 / 214、DB34、身份图标、签名、依赖、个人构建菜单以及工作/群组/脉搏的原生成行为。不 assemble APK/AAB、不生成 ZIP、不 commit/push/tag/发布、不操作设备或真实数据。桌面构建菜单仍由维护者自行使用。
- `Character.presence` 默认关闭；感知信息按通知白名单/媒体/前台包名/可选白名单截图读取，通知只在限时内存队列，图片不落盘。敏感应用门禁覆盖工具与主动入口；`presence_now` 仅在开启的 ROLE 注册并为 L0 只读。
- 所有主动入口统一配额 claim；`used + 1` 与冷却起点在生成前原子同步落盘。失败 claim 仅同 day 回滚 used、冷却保留；取消传播。禁止 `reserved`、attempt 持久化和重启对账。消息写入与按会话/节点/消息 ID 查库确认持有同一会话写锁：Committed 保留配额、NotCommitted 先清内存再回滚、Unknown 保留配额且不通知；flush 后处理失败不推翻已提交事实。持久化在 NonCancellable 内完成且不切 dispatcher。
- 4102 slot / 4103 夜间 / 4104 跨日闹钟分离；Boot/Alarm receiver 只 enqueue Worker。调度覆盖 day+排期配置指纹、当天改配置重排、时区强制重排、并发 slot 核验、各角色不同夜间阈值、无剩余 slot 清理派发链。脉搏监听只增加角色专用分支，PulseRuntime / PulseScheduler / PulseNotificationInbox 保持原样。
- 角色设置页、角色详情入口、Debug 手动触发和角色删除缓存清理已接入；角色编辑沿用差量合并，避免覆盖 presence 字段。三语言资源各新增 39 key：总数各 2,940 个唯一 key、集合一致、占位符一致；任务书“约 40”按实际使用 key 实施，不人为添加未用资源凑数。
- 验收只针对 GitHub 发布变体：`./gradlew :app:compileGithubDebugKotlin :app:testGithubDebugUnitTest spotlessCheck --rerun-tasks --no-daemon --console=plain` **BUILD SUCCESSFUL**，7 分 46 秒，245 个任务全部执行；GitHub Debug App JVM 测试 178 套件 / 1,231 项（1,230 通过、1 跳过、0 失败/错误），包含本批 27 项回归。SpotlessCheck 与 GitHub Debug Kotlin 编译通过；本次命令不包含 Play Debug。存在 `UsageEvents.MOVE_TO_FOREGROUND` 弃用警告及仓库既有 Kotlin 警告。未运行 Lint、assemble、APK/AAB/ZIP。
- 三语 XML 检查：`values`、`values-zh`、`values-zh-rTW` 各 2,940 个 string、零重名、key 集合与占位符一致，相对基线各 +39。Manifest 三个角色 receiver 均 `exported=false`；依赖文件零 diff；版本仍为基线 `3.3.4-work.1 / 214`，DB 仍 34。受保护的 PulseRuntime / PulseScheduler / PulseNotificationInbox SHA256 与基线一致，Git index tree 未改，`git diff --check` 通过。
- 当前未提交/未推送/无新 commit hash。最终日志与可回滚 patch 见 `artifacts/f024-phase3-20261208-125443/`；详细文件清单、回归点与待设备验收见 `docs/f024-phase3-presence-20261208.md`。真机闹钟/厂商后台限制、权限、UsageStats 延迟、通知/媒体、OCR 外发、跨午夜恢复与真实供应商取消/落库边界仍须维护者验收；JVM 结果不代表设备验收。

## 当前合并：上游 3.3.4（2026-12-04）

- 本轮以任务包「合并上游3.3.4」为准，基线 `69d31714`，固定上游 tag `3.3.4` / `4a05c408`；目标 `3.3.4-work.1 / 214` 覆盖下方旧版号约定，DB34、应用身份图标、签名读取、依赖和个人构建菜单保持。
- 只做源码合并、编译/JVM/格式与静态检查、根说明；不构建 APK/AAB/ZIP，不自动 commit/push/tag/发布，不操作设备或真实数据。保留角色做梦提示词和前批全部本地功能。冲突已解决的 merge 由维护者后续自行提交。
- 发送后滚动实际为置顶我的消息/跟随回复两项，旧配置默认跟随回复；群组发送与重生成接入同一选择。工作/角色/脉搏草稿由 ChatVM 管理，群组保留 GroupVM 独立输入；分享文件仅走原附件路由一次。脉搏顶部卡片需计入滚动索引，供应商加载动画保留。
- 三语各 2901 个唯一 key，集合一致；不引入其他语言。QuickStartCard、QuickStartComponents、needsSetup 与快速入门列表项必须保留，今后上游合并继续复核。验证与取舍见根 DELIVERY、CHANGES 和 `docs/upstream-3.3.4-merge-20261204.md`，设备行为仍待维护者验收。

## 当前增量：做梦输入超限与后台预算（2026-12-02，优先于旧后台预算口径）

- 承接 F024 2.5 期/两项工作区修正，不改版本、DB34、身份图标、签名或前批脏改；仅源码/编译/JVM/静态检查及根说明，不生成 APK/AAB/ZIP，不提交/推送/tag/发布，不接触设备或真实账号/记忆；个人构建菜单及自动 Lint 移除结果不动。
- ContextBudget 仅后台使用：上限等于模型配置的正数 contextLength，仅非正值回退 32k；不改 Model.contextLength 默认 1M。模型编辑页展示/允许调整窗口，选择模型时优先采用模型级注册表/缓存元数据，不按提供商类型一刀切；输出预留 2k～8k 且请求 maxTokens 与之同步。统计完整消息 parts、system、工具 schema/描述和封装余量，不把 toText() 当完整请求；只是估算，不承诺供应商精确 token。
- 做梦只切最近压缩点之后，initial/pending/recentContext 同界且保原编号/脉搏语义。完整请求逐级减对话→recent 6/3/0→单条 4k/1.5k 到 2k/750→逐条记忆 200/100/50→轮次 12/6/3；最低档不合格不发请求，每个 Agent 步骤也重检工具读回。
- 成功只推进实际提交轮次；减少轮数必须重算时间进度，不能拆同时间戳组或越过未提交轮次。预算拒绝抛专用本地异常沿调度器原失败暂停通路，不返回会重启空闲计时的 null；自动超限静默记录并暂停，手动整理显示原因。不改生成/调度循环、工具契约、记忆格式或 schema。压缩前未整理轮次不再逐条补整理，CHANGES 必须披露。
- 两条压缩入口均计完整请求和输出预留；超限在供应商/重试之前停止，不暗中剪历史后仍创建全范围检查点。输出被 length/MAX_TOKENS 截断亦不写检查点。主聊天 buildStep/system、宏七文件/正则语义/标题建议默认参数保持。
- 已存在的风格笔记自动/手动强化共用预算，只裁请求副本；关闭/删除保护、静默失败、取消传播与无自重试仍保持。英文/简中/繁中各新增输入/输出两条压缩错误 key；后续 work.4 再各新增上下文长度说明，当前每种语言 2896 个唯一 key，无 values-ar。
- 本批权威结果见根 DELIVERY.md、docs/dream-input-budget-20261202.md 与独立 artifacts 证据；旧 APK/测试及失败日志不当成本批成功。真实模型 token、后台/压缩/记忆效果留维护者验收。

## 当前修正：work.4 启动、Tab、角色记忆（2026-12-02，承接本批预算修正）

- 角色启动只在 `characterId` 明确指向有效角色时进入其匹配会话或新建带开场白会话；没有明确选择进入角色列表。工作/群组/脉搏和外部 Intent 不改。
- CharacterDetail 的 Tab 以角色 ID 为 rememberSaveable key，PulseSettings 以 initialTab 为 key；角色转移向导不改单个 step，整页离开后从头开始。
- 角色记忆 UI 仅文件/设置两个 Tab。首次进入按每角色默认空 Set 标记，将历史 row memory 追加搬运到 `/memory.md`，用乐观版本写，冲突不删源数据；提交后删 rows 并标记，删除失败记录日志、标记以避免重复追加；中断重进通过识别已写入尾段避免重复。工作模式 row memory 页面和工具不动。
- 模型上下文上限依所选模型的正数 contextLength；选择模型优先采用本地模型注册表/缓存目录的具体模型元数据，页面可手动修改。不对模型/兼容中继混用单一供应商硬编码值；无效窗口仅回退32k。
- 本批只源码、编译/JVM/静态检查与根说明；不出 APK/AAB/ZIP，不提交/推送/tag/发布，不操作设备或真实数据；版本3.3.1-work.4/213、DB34、图标/签名逻辑保持。权威过程与验证见根 DELIVERY 和 `docs/work4-fixes-20261202.md`。

## 当前工作：F024 2.5 期与两项工作区补充（2026-12-02，优先于历史交付口径）

- 维护者恢复为自行使用桌面菜单构建/打包/上传；本轮只改源码、编译/JVM/静态检查和根说明，不 assemble APK/AAB、不生成交付 ZIP，不 commit/push/tag/发布、不操作设备或真实数据。保持现有版本/DB34/身份图标与新签名读取逻辑；个人工具仍在项目外，不改功能、不进源码包。
- 角色 editor 必须按“原 editor→目标”的差量合并到最新设置，32 个映射字段加 systemPrompt/presetMessages；选择集合按增删 delta，不能照任务示例比较最新值与旧目标，不能加锁或改变工作助手页面。provision 的工作区匹配守卫保持。创建填非空名称后才写入，取消不写；完成只等待实时保存、校验并返回，删除仍在卡片页。
- 风格笔记三字段有默认值，60 Unicode 码点/精确归一去重/12 条与前版快照；ROLE 工具 L2，Partial/AskAll 明确审批、AllowAll 可免。自动周期默认 0，只在成功 Completed 后捕获会话并独立后台处理，内存去重与有界单会话 in-flight；失败静默、取消传播、无自重试，设置被删/关闭不迟写。不改生成循环，注入只复用 StylePackTransformer，宏七文件/正则/applyInjections 不动。
- 工作区备份最终按 workspaces/{unassigned|chat|group|character|pulse}/{实体ID或workspaceId或default}/files/...，取 Settings.pulse（示例 pulseConfig 非真实字段），实体孤儿/未知 owner 降级未归属。读同一私有 DB 快照；恢复先解析 staged 设置与 DB，再按 ID 找 root，不用名称/当前安装猜路径。没映射跳过记日志；三种备份均勾工作区即自动选中并禁用数据库，后端也强制依赖。只本地 files、不带 linux/rootfs、不跟随链接，保留 PendingRestore.targetFile/原 journal 回滚及未选文件；路径和重复目标校验不放宽。
- pulse 在原 lifecycleMutex 内检查并返回已有最早实体；共用按钮和管理页已存在时隐藏创建。checkIntegrity 在旧 sharedRootfs 清理后，仅把多余 pulse 的 owner 变 null，最早优先、同时间按 ID，不删文件；DAO 无 setOwner，持锁内用 upsert(copy(owner=null))，禁止再嵌套调用 repository.setOwner。其他归属多工作区和重名错误保持，不改 PulseWorkspaceProvisioner。
- androidTest 先实际取 10 条旧 API 编译诊断，适配 GroupStorageTest 的 assistantIds；MessageNodeStatsTest 保留行记忆迁移覆盖，改用 memoryEntityDao().transferRows 并断言目标重建 ID、来源清空及其他 scope/目标旧行保持。逐条记忆仍存在，不能把 DAO 拆分误判为功能已删除；其余统计/群组测试与 ICU 源码保持。不增加测试依赖，不改变引擎为新测试凑断言。Android ICU、设备触摸、真实模型及真实 S3/WebDAV/备份重启恢复仍需维护者验收，JVM/源码编译不能冒充真机结果。
- 三语最终各 2893 个唯一 key（2870+23），无 values-ar。新结果仅以根 DELIVERY 和 docs/f024-phase25-and-workspace-20261202.md 为准，失败/中断日志不能算成功。参考项目外两仓已从本地备份恢复至 /home/ziwa/CDX/rikkahub-references/F024，固定原 pin 且干净，未 fetch/更新/删除，不进源码包。

## 当前交付：F024 合并修正与新正式签名（2026-12-01）

- 维护者明确要求本批合并发送修复、补充五角色记忆页、一次性角色回滚及签名重建迁移，并交付三个 GitHub Release（ARM64/x86_64/Universal）、精简源码 ZIP 和说明；本批授权覆盖历史“不构建 APK/ZIP”约定。只交付GitHub渠道，不构建或发布Play/AAB。目标为3.3.1-work.3 / 212，DB34、包名及原应用身份图标保持。未获提交、推送、tag、发布或设备操作授权。
- 宏 outlet 正则的字面花括号两端都必须转义；JVM 正则测试不能代替 Android ICU 验证。发送/生成的 Throwable 兜底必须显示失败并终止本轮，CancellationException 继续传播，不修改三方宏七文件或正则引擎语义。
- CharacterMemoryPage复用原ItemizedMemoryTab/MemoryFilesTab，scope仍为character.id；助手记忆页保持原样。三语各只新增character_memory_title与character_memory_page_desc，实际2868→2870。角色逐条记忆参与原请求注入；转移记忆候选默认全选，可手动取消。
- characterRollbackVersion默认0，首次加载后、路由初始化前完成角色→同ID助手转换；先尽力备份原角色数组，取消传播，设置失败不放行首屏。只保留启用的人格模块及原映射配置，清角色列表/选中ID/deletedCharacterIds；记忆、scope、会话归属及DB不搬不删，旧迁移提示不再弹出。无角色时仅写标记，标记≥1不重复转换；恢复211备份后的启动同样会执行。
- 新密钥由维护者生成于2026-11-30；私钥及密码仅留仓库外私有目录和忽略的local.properties，不入源码包或日志。storeFile使用绝对路径，现有签名读取逻辑不改；逐APK验签并比对新指纹。升级说明必须醒目要求用户逐个工作区打包导出内容、完整导出应用数据和文件到电脑/独立介质并核对，再卸载旧版、安装新版并恢复；rootfs需重装。手机备份核对、卸载安装、恢复和真机验收留维护者执行；新签名不能覆盖旧211包，角色空列表为合并回滚后的预期行为。
- 本机环境补齐、编译/JVM/Lint、APK验证与交付清单以根DELIVERY及artifacts/3.3.1-work.3/f024-merged-20261130中的本次结果为准；不得把中断日志或历史测试当成本批成功。源码根含DELIVERY，继续排除个人工具、凭据、缓存、产物和权重，保留原有必要native依赖。

## 当前补充：F024 第二期角色设置整页对齐（2026-11-26，补充四）

- 保持3.3.1-work.2 / 211、DB34；产品仅改CharacterPage及三语各+character_page_search_placeholder，实际2867→2868，包中2866→2867为旧计数。参照现有AssistantPage的搜索/FilterChip/Card/ItemActionMenu/拖拽组件，不改助手页、抽屉、选择器、设置页或角色详情页。
- 页面Column中固定模式/转移行、搜索与标签，再放带weight的LazyColumn；列表仅角色项参与拖拽，末尾旧孤儿历史原区块不变。补充三的deletedCharacterIds LaunchedEffect原样保持；新菜单删除仍先共用cleanupCharacterConversations清会话再移除角色，错误用现有message显示，取消继续传播，不额外写deletedCharacterIds。
- 标签由角色自由字符串聚合，无全局表；名称忽略大小写、标签OR、两类过滤AND，过滤时手势和排序回调均禁用。标签消失时去掉已失效选中项，避免隐藏筛选无法解除；排序按拖拽key在最新Settings中移动，不用旧整列表盖掉导入/编辑/删除。
- 卡片20dp/头像48dp/强调标题与助手页一致；启用记忆才显示既有assistant_page_memory_count，来源为该角色文件记忆Flow；最多两标签及+N。菜单仅新聊天/删除，可删光；新聊天/导入/创建/开场白原实现保留，不加复制角色或heroAnimation。Scaffold Insets消耗与助手页一致，Flow按角色remember。
- 自查不能按包中旧grep数字误删：cleanupCharacterConversations在本页有2个调用（原孤儿清理+新菜单删除），deletedCharacterIds还在必须保留的旧历史兜底区引用。维护者自行构建，代理只编译/App JVM与静态复核、更新根DELIVERY和台账；无APK/ZIP/提交/推送/tag/设备或真实用户数据操作。

## 当前补充：F024 第二期角色设置与连带删除（2026-11-26，补充三）

- 保持3.3.1-work.2 / 211、DB34；补充三覆盖补充二保留弹层末尾列表入口和孤儿会话长期保留的旧口径。三个标题改character_settings_title，删弹层末尾重复item及三语character_list_title；三语仅+1/-1与删除确认文案，各2867总数不变，任务包2865为漏计补充二的旧值。
- 删除角色先清全部会话再更新角色/选择ID，deletedCharacterIds原字段及写入保留。进入角色设置页按pending快照清旧孤儿，整批成功后才在最新设置中减pending；失败/取消不清ID，不自循环重试，兜底历史区块及原交互保留。
- 当前源码的会话在内存中权威，不能照示例直接删库后让后台生成写回。两入口先复用现有ChatService.deleteConversationsOfAssistant清会话/停止生成，再走新增Repository.deleteConversationsOfOwner复用deleteConversation核查清理；不改ChatService、会话锁、原单会话删除、DAO或schema。
- CharacterConversationCleanup仅串行会话清理、持久化清理和最终设置提交，错误/取消传播，UI用原错误区域显示失败，不吞错后删除角色。新增11项JVM验证顺序、等待、失败保留、下次重试、并发新增ID与取消；无新依赖/持久字段。AssistantPicker、SettingsNormalization、角色数据结构、群组/脉搏及原图标保持。
- 维护者自行构建APK/源码ZIP，本轮只编译/App JVM及静态复核，更新根DELIVERY和台账，不assemble/归档/commit/push/tag或操作设备。不对真实用户数据执行清理；功能运行后的角色会话删除不可撤销，不能将代码回滚等同于恢复数据。

## 当前补充：F024 第二期角色入口与选择器（2026-11-26）

- 当前工程已由维护者构建脚本设为3.3.1-work.2 / 211；本包按此基线叠加，DB34不改，不回退到下方历史210。只改角色UI入口与选择器及三语/台账，不改数据、宏/正则、生成或原应用图标。
- SettingPage中ROLE进CharacterList、CHAT进Assistant，两者互斥；角色全局正则入口仅ROLE。共用浏览器/语音/媒体/Web服务的CHAT或ROLE条件保持。
- 新CharacterPicker同构于原AssistantPicker的抽屉行及底部弹层，沿用现有sheetState展开/隐藏方式；不改AssistantPicker、不改selectedCharacter或切换角色的会话导航语义。群组/脉搏分支和孤儿角色会话处理不在本批。
- 三语各加两个key；任务书§6的前缀计数应为2，两个精确key各1。Screen.Assistant的路由注册保留，实际导航入口仍只有CHAT设置项和抽屉工作分支两处，不按宽泛前缀误删AssistantDetail等路由。
- 维护者自行构建APK/源码ZIP；本轮只编译/App JVM与静态复核，更新根DELIVERY，不assemble/归档/commit/push/tag或操作设备，保留全部既有dirty改动。

## 当前批次：F024 第二期角色转正与酒馆核心（2026-11-25）

- 主任务书叠加六处校正、包04～07及维护者最后的「变量通道状态接线与重试节制」，后者优先。保持3.3.1-work.1 / 210、DB34；不新增依赖、不改schema、原应用及关于图标，仅保留三语。下方第一期实验开关/长按重跑迁移规则为历史，已由本批转正取代。
- 角色四模式常驻；experimentalCharacterMode只保留序列化兼容，不再控制入口或请求。默认模式仅CHAT/ROLE，先等待设置加载，再选择、同步uiMode、开放首屏；外部会话优先，目标解析只执行一次。默认选择和老用户迁移共用when，角色列表继续提供手动转移。
- 世界书仅角色会话；工作/群组/脉搏不显示、不注入，原绑定字段及数据不删除。继续使用Lorebook和RegexInjection，原PromptInjectionTransformer、StylePackTransformer、RegexOutputTransformer保持；深度注入通过独立保角色插入器。
- 花灯固定c988e47d72230b5d18423879d58a11298b841668为主，Plus固定a2cab03cc27641dff8888590f2397f8bf2304d97补充。宏七文件及正则引擎语义原样；只适配来源、应用级变量存储和请求接线，不搬参考Compose页面，不更新/删除参考仓库。
- 宏变量按scope共享store/锁；单消费者App级SupervisorJob，合并通道只传唤醒，快照/屏障独立。offer与latestVersion、取批与inFlight、写结果与回落必须各自同锁；flush按每scope的max(latest,inFlight)，注册即判，成功清错。失败保留快照、不自唤醒；仅下一次offer/flush重试，不在主循环while-retry，不用sleep轮询。正常/取消/失败及输入、编辑、压缩入口均确认落盘；未flush前强杀不保证不丢。
- V2/V3 PNG/JSON角色卡保留原始快照与未知扩展；大于256KiB明确降级，不承诺无损。PNG原图保留，解析元数据解压16MiB上限；java.util.Base64适用于minSdk26且可直接JVM验证，不加依赖。空正则草稿保留以便输入，执行层排除空模式；该清洗例外见实施记录。
- 已分三批编译/JVM，最终验证、参考差异和逐项待验见DELIVERY及docs/f024-phase2-implementation.md。维护者自行构建APK/ZIP，根DELIVERY必须入源码包，个人脚本排除；本轮不assemble/归档/commit/push/tag/发布，不操作设备，保留前批闹钟、附件与Shizuku改动。

## 本机脚本修正：终端输出误入源码（2026-11-25）

- 维护者要求修改个人构建/上传脚本。根目录已跟踪的 `fer and mode switching"`、`tatus --short` 确认为less帮助和Git差异输出，移至artifacts/terminal-output-cleanup-20261125-emHGQP可恢复保留；下次正常源码提交应包含两文件删除，不改写历史、不自动提交或推送。
- 个人打包工具统一按Git的NUL路径列表预检根目录疑似shell片段，含未修改的已跟踪文件与未忽略新文件。Release/Debug在Gradle前、源码上传在认证/自动提交前、直接打包在创建ZIP前阻止异常；打印转义路径，不自动删除不明文件，不把文件名作为shell代码执行。
- 个人脚本及离线测试仍仅留本机、排除源码ZIP。正常中文/空格/单引号文件名可归档；保持三Release、单ARM64 Debug、版本输入、日志与DELIVERY规则。本轮仅跑隔离模拟流程，不生成工程APK/源码ZIP，不动应用版本或产品功能。

## 当前增量：脉搏 Shizuku 仅限 Doze 白名单（2026-11-25，补充二）

- 基于当前3.3.1-work.1 / 210、DB34叠加；先参考保留的Kai DaemonController及PalmClaw后台服务启动策略。依赖api/provider固定13.0.0，不复制参考源码、不更新或删除参考仓库。
- keepAliveShizuku持久字段默认true且仅用于Doze白名单；唯一Runtime接入点为ON_START，等待设置加载后以两个开关及当前前台状态为门槛，ready后每进程最多一次（失败也不循环）。删除Shizuku服务启动方法、am命令及拒绝分类辅助函数，原startDaemon失败仅打日志。
- 新Provider使用INTERACT_ACROSS_USERS_FULL保护，只查询两个Shizuku包；不申请新Android系统权限，SDK合并的API_V23是Shizuku自定义授权。无自动授权、安装引导、模型shell工具、截图、定时器或私有binder实现。
- 两条管道并行有界内存排空；shell进程独立10秒上限、取消/异常销毁并关流，取消继续传播。该上限仅用于白名单命令，不恢复任何聊天/心跳生成超时。设置页复用revision，监听binder与权限结果、白名单完成信号；只有两个开关均开启且系统真实电池豁免时显示已加入白名单，否则ready仅显示既有“已允许”。
- 保留PulseDaemonService/AlarmReceiver/BootReceiver未导出及原代码、PulseScheduler/Claims和调度锁。V5普通shell手动启动私有服务预期not exported；V5b白名单实际写入和V4厂商冻结收益均待真机确认。Shizuku不负责外部复活，不保证OriginOS遵循标准白名单；导出服务+DUMP及打开RouteActivity仅为后续方案，本轮不做。首次授权后下次进前台尝试白名单，不另加触发源。
- 只改源码、三语与交付台账；编译/定向JVM后更新根DELIVERY。维护者自行构建APK/ZIP，本轮不commit/push/tag，不操作设备。上一批闹钟和角色坏附件增量完整保留。

## 当前修正：角色转移坏附件与移动原因（2026-11-25）

- 按维护者新包叠加当前源码，保持3.3.1-work.1 / 210、DB34及上一批后台闹钟增量。覆盖下方11-24“所有附件复制失败都中止转移”的旧口径：源文件缺失/不可读时保留原URL、消息和其他成功副本，并在成功转移后提示数量；目标写入或数据库失败仍中止，只清理本次真正复制出的文件。
- FilesManager仅对角色附件启用源读取容错；共享复制流的普通聊天行为不改，无附件大小阈值。源端异常和目标端异常必须区分，不照抄任务书runCatching全部吞掉的示例，以同时满足R1/R2与V4磁盘满回滚。
- canMoveToCharacter / canMoveMemory改为原因枚举的薄封装，条件与优先级不放宽。助手级默认助手/群组成员、记忆级全局/助手共用/角色引用分别显示具体原因。transferMemory及duplicateForCharacter字段语义保持。
- 三语各加5条原因+1条完成提示，删除原笼统原因key，数量一致。代理完成编译/定向JVM及根DELIVERY，维护者自行构建与真机截图；不commit/push/tag、不生成APK或源码ZIP。

## 当前修正：系统闹钟后台调用（2026-11-25）

- 依据维护者的「闹钟后台可用」任务包实施；包中209/b03cd5b2为旧基线，维护者已说明差异正常。以本地f71dba5a为改前基准，保持3.3.1-work.1 / 210、DB34，不回退角色及上游合并成果。
- set_alarm仍仅调用系统Clock的ACTION_SET_ALARM / ACTION_SET_TIMER；保留参数、EXTRA_SKIP_UI和L2_CREATE。工厂注入Context，使用applicationContext+NEW_TASK；删除旧闹钟专用Activity跟踪及注册，不再拒绝所有后台请求。
- SYSTEM_ALERT_WINDOW仅增加系统设置授权入口，回到通用设置页刷新实际授权状态；不写新DataStore字段、不自动拉起授权页、不自建闹钟引擎/响铃服务/开机重排、不加无障碍或全屏Intent。
- nextAlarmClock只提供最佳努力证据：前后读取成功、时间变化且匹配所请求的时分才verified=true。倒计时、较晚闹钟、相同闹钟或无法读取均不得用既有闹钟冒充验证成功。未获后台启动豁免且无法验证返回background_blocked；已有豁免但无法确定时保留request_sent/verified=false，明确要求到系统时钟核实，不假称已保存。
- 任务书§2.2的「after非空即算验证」及用无变化一律推断拦截互相矛盾，采用上述保守口径。悬浮窗不等于保证ROM已允许后台弹出；iQOO/OriginOS的两种权限实测继续待维护者验收。
- 本轮只改源码、三语及CHANGES/FEATURES/DELIVERY，运行编译与定向JVM，不生成APK/源码ZIP、不commit/push/tag；日常由维护者使用个人脚本构建。

## 当前修正：角色记忆转移与模式切换（2026-11-24）

- 修复角色转移页复制/移动选择触控范围、记忆全选/反选；迁移写入不限于 48 KiB AI 记忆预算，但保留路径规范化、乐观版本校验及共享记忆移动保护。共享范围只能复制时，UI 要明确解释，不得误删其他助手/角色共用数据。
- 对话附件迁移不施加文件大小限制；复制失败要保留可读原因，不能静默跳过后误报成功。附件保存在 upload/<conversationId>/... 时，ManagedFile 的逻辑分类仍为 upload，但 relativePath 必须与磁盘实际相对路径一致。
- ChatPage 的会话模式同步不能监听 settings.uiMode，否则模式切换导航完成前，旧会话会把用户选择写回。会话 id / 类型 / 加载状态仍须触发正常模式对齐。
- 本批版本保持3.3.1-work.1 / 210、DB34；只做编译和定向 JVM 测试，不构建 APK/源码 ZIP，不提交/推送/打标签。长按入口、记忆选择手感、附件实机读取及角色模式触摸切换均由维护者装包验收。

## 当前操作：源码归档与维护者手动推送（2026-11-20）

- 维护者明确要求本次打包源码并提供推送命令，授权生成源码 ZIP；版本3.3.0-work.2 / 208、DB34不改，不重新构建APK。覆盖下方F023代码实施阶段的“不生成ZIP”口径，日常自行构建约定保持。
- 根含DELIVERY，继续排除八个个人构建工具、权重、缓存和凭据，保留Gradle/CI/项目工具、原有必要jniLibs与F023新增兼容文件。产物和核验清单放artifacts/3.3.0-work.2的独立source-for-github目录，不覆盖旧交付。
- 本轮不自动commit、merge、push或打标签；维护者在原Git仓库执行给出的提交/拉取合并/普通推送命令，不在解压目录推送、不强推master。归档前只读fetch核对origin/master与本地HEAD一致；归档不改变既有index状态。

## 当前批次：F023 永久移除本地模型（2026-11-20，覆盖全部旧 F020 约定）

- 维护者指定 `3.3.0-work.2 / 208`，覆盖任务包保留207的旧口径；DB34、原 launcher/about 身份图标不改。代理完成实现、编译/单测与根 DELIVERY；APK/ZIP由维护者自行构建，不commit/tag/push/发布。
- F020 已永久下线，删除本地供应商类型、推理模块/子模块、JNI/Vulkan、加载通知、预算省略与专用UI/文案；不得在上游合并时重新套回旧F020接线。下方所有F020及其补充仅作历史记录，恢复基线为be5ed028。
- R1 的本批明确例外：删两个Settings开关及本地供应商子类之前，先验证providers列表的旧类型过滤；Settings完整JSON与SettingsFields独立DataStore字段必须共用ProviderListCompatSerializer。只忽略已移除的类型，不吞未知供应商/损坏配置，不重置全部设置。
- 全局聊天模型失效才回落现有第一个模型；其他五个非空专用槽位保持。助手、组员、脉搏的失效可空引用清除。旧enable_memory_fusion/enable_local_gpu磁盘键不主动删除；已下载GGUF及local_models目录不动、不加清理UI。
- 保留F021 Markdown/HTML回退、F022 ClientContext/服务端工具、普通API完整system/工具/压缩行为、Google视频与工作区上传；仅values/values-zh/values-zh-rTW，各移除103key后2616key。
- 源码归档继续包含DELIVERY、原有必要jniLibs并排除个人脚本；不再要求.gitmodules或本地推理模块恢复材料。删除/恢复清单、验证证据与手机待验见docs/44-记录-本地模型下线（F023）.md及DELIVERY。

## 当前修正：F021 HTML / SVG 预览回退（2026-11-20，覆盖下方旧预览边界）

- 依据维护者新任务包，只回退 HTML / SVG：恢复原 `loadDataWithBaseURL` + 固定虚拟源，不使用资源拦截或脚本按钮，不重新加入网络加载限制。删除原拦截器、解析器和专用测试，共三个文件；Git 基线 `532dee9e` 可恢复。
- Markdown 渲染器、相对图片、聊天共用图片路径、1 MiB 限制及三条文案保持；大小常量从删除文件移至编辑页，HTML / SVG 不再检查该阈值。FILES 保存 / LINUX 只读及原 512 KiB 读取保护不变。
- 公共 MIME 工具/测试、WebView 可选 requestInterceptor 默认 null、remember(state) 与更新 client 保留不动；该扩展点当前没有调用方。F022、版本 3.3.0-work.1 / 207、DB34、应用身份图标不改。
- 三语仅各删除脚本开关一条，实际为 2720→2719 key；任务书各2717的计算错误不得通过额外删文案凑数。维护者自行构建 APK / ZIP，代理只做适量编译/测试并更新 DELIVERY，不 commit/tag/push/发布。

## 个人构建工具与源码归档（2026-11-20，优先于下方历史打包口径）

- 维护者本次明确授权代理生成源码 ZIP，供维护者自行推送；不重新构建 APK、不提交或推送。后续日常仍由维护者自行构建。
- 桌面菜单及配套工具仅供维护者个人使用，源码 ZIP 固定排除 tools 下的 build-delivery.sh、collect-delivery-apks.mjs、package-delivery-source.mjs、summarize-delivery-tests.mjs、test-build-delivery.mjs、BUILDING.md，以及历史 package-local-release.mjs、summarize-jvm-tests.mjs。保留本机文件，不整目录排除 tools；Gradle wrapper、CI 和其他项目工具照常归档。
- 六个新增个人工具文件由本机 `.git/info/exclude` 忽略，避免普通 git add 误收；历史已跟踪文件不改 Git 状态。源码根必须含 DELIVERY.md，继续保留既有必要 native 依赖，排除凭据、缓存和权重；F023后不再要求本地推理子模块材料。

## 构建堆内存（2026-11-20）

- 桌面构建脚本沿用工程/用户 Gradle 的 `org.gradle.jvmargs`，不得再以固定 2560m 覆盖。当前工程 `gradle.properties` 为 `-Xmx8g`；正式三变体压缩曾因脚本压低堆上限在 packageGithubRelease / ApkFlinger 抛 Java heap space。保留单 worker 与构建矩阵；代理不擅自重跑 APK 打包。

## 构建版本输入（2026-11-20，覆盖旧脚本直接读版本及只填版本名的口径）

- 维护者自行构建时，桌面菜单选 Release / Debug 后弹出 `x.x.x-work.x/xxx` 输入框，同时填写 versionName / versionCode；下次默认预填上次确认的完整内容，状态放 `.gradle/delivery-last-version.txt`，不进入源码包。确认后同步更新工程两个字段，不另行自动递增；APK和源码内版本必须一致。旧状态只有版本名时补工程当前versionCode。取消不得修改工程或启动构建。
- 代理本轮仅修改/验证构建工具与文档，不主动生成应用 APK / 源码归档。Release 三变体、Debug 单 ARM64、两者根含 DELIVERY 的规则保持。

## 当前批次与长期交付方式（2026-11-20，F022 / F021）

- 维护者最新指令：以后由维护者自行构建 APK 与源码 ZIP；代理完成代码、适当编译/单测检查并更新根 DELIVERY.md，不自动执行 assemble 或生成交付归档。此指令覆盖本包及历史 APK/ZIP 交付要求。桌面 TUI 的 Release 三变体 / Debug 单 ARM64 与两者附源码的规则保留；打包脚本必须包含 DELIVERY.md。
- 本包先 F022，再 F021；各批单独完成 Kotlin 编译检查，不混批。保持3.3.0-work.1 / 207、DB34，不commit/tag/push/发布、不操作真实账号或设备。
- F022：ReadUrl 独立内置开关；服务端工具声明仅 DeepSeek 方言，F007 hasTools/reasoning 回传守卫不改。latest_reminder仅DeepSeek Chat Completions，逐user使用消息日期；其他协议进system。新配置默认开，旧JSON不得被默认值静默开启；ClientContext不是Tool。
- F021：Markdown复用MarkdownBlock，保留聊天绝对图及外链行为；HTML资源只由虚拟HTTPS源拦截读取，默认禁脚本，禁file/content及外网，canonical路径限制在文档目录。大于1MiB只源码；FILES保存与LINUX只读保持。实际resolveFile仅返回文件，不能照抄任务书将其作为目录解析。

## 本机构建入口（2026-11-20）

- 维护者要求桌面 TUI 自助构建：`tools/build-delivery.sh` 无参数打开菜单，或显式传 `release|debug`。Release 固定交付 ARM64/x86_64/Universal 三个 GitHub APK；Debug 仅 ARM64；两种都生成精简源码 ZIP。此为新的构建工具约定，覆盖以下历史“只提供 Release”的脚本口径。
- 实时日志和末尾产物/测试/耗时摘要在独立 artifacts 目录保存；完整 JVM 单测失败停止，Lint 结果单列且不得误报通过。源码根含 DELIVERY，排除凭据/缓存/权重/个人构建工具，保留原有必要 native 依赖。
- 本批只验证构建工具，不主动重新构建应用、不改版本或产品行为、不提交/推送/发布。使用方式见 `tools/BUILDING.md`。

## 当前批次：F020补充五与六（2026-11-18）

- 保持 `3.3.0-work.1 / 207`、DB34；承接补充四。沿用维护者最新交付范围：仅 ARM64 GitHub Release APK 与根含 `DELIVERY.md` 的精简源码 ZIP，不生成 Debug，不自动 commit/tag/push/发布，不操作设备、真实账号或下载模型权重。
- 补充五：本地提示预算降级状态只存在进程内、按会话提供给 UI；不进 StreamChunk/数据库/下一轮上下文。关闭以空集合标记同会话已关闭，直到进程结束；切换会话不清状态。媒体降级正文不动。`<think>`/`<thinking>` 兜底只在原 reasoning 缺失/为空时运行，避免 fenced/inline code；原生 reasoning、工具字段及 StreamChunk/消息数据结构保持。
- 补充六：llama.cpp 固定 pin `b1b770d9…` 与子模块不修改。显式 `enableLocalGpu=false`；CPU 设置传 `n_gpu_layers=0` 和空 device 列表，保留原 CPU 执行路径。GPU 设置只选 Vulkan GPU/iGPU 并请求99层。模型或上下文加载失败时释放GPU半成品、最多回退CPU一次；取消不触发回退，设置不被回写。内存融合、ContextPlanner、提示预算不改。
- 固定 pin 实际使用 `GGML_VULKAN`、Vulkan CMake `glslc` component 与 `SPIRV-Headers::SPIRV-Headers`，已独立配置验证。主机需要 glslc、Vulkan 开发头与 SPIR-V headers；CMake可经 `LLAMA_GLSLC`、`LLAMA_VULKAN_INCLUDE_DIR`、`LLAMA_SPIRV_HEADERS_DIR` 指定本机位置。不得以关闭 Vulkan 绕过工具链错误。
- `vulkan-android.cmake` 在构建目录生成 Android 兼容的 Vulkan 源文件，3 处特性查询走运行时 dispatch，入口缺失由现有 CPU 回退处理。JNI 只在显式 GPU 加载时注册 Vulkan 后端，minSdk 26。
- 主要落点为 `LocalPromptNoticeStore`、ChatService/ChatRequestFactory登记、ChatPage提示条、`InlineThinking` 与 llama JNI/runtime Vulkan开关。AGPL更新记入 CHANGES；本轮文件映射、构建/包体、toolchain、待维护者实测与回滚边界见根 `DELIVERY.md` 和 `docs/f020-supplement5-6-change-map.md`。
- `test :app:assembleGithubRelease` 成功（9 分 20 秒）。279 套件、1,872 项，1,870 通过、2 缺语料跳过，最终调用复用了最新 JVM 报告。APK 31,913,762 bytes，原签名、ARM64、207、原图标、三语、21 JNI 出口和推理库 16 KiB 对齐均通过。A1–A6、B1–B5 及 G2–G8 真机待验。

## 当前批次：F020补充四提示预算（2026-11-18，覆盖旧默认16K口径）

- 保持3.3.0-work.1 / 207、DB34。读完补充四00/01；随包02-AGENTS与改前本地一致。维护者最新要求仍为ARM64 GitHub Release与根含DELIVERY的精简源码，不生成Debug APK，不commit/tag/push/发布。
- 只给withLocalModels中新导入模型默认8192，已存contextLength及Settings/Model/Assistant字段不改。本地按字符/3估算system+工具schema，超过输入55%先省略工具及其systemPrompt/技能列表，仍超过75%再省略两类记忆；不截断人格或原消息，不存估算。
- 实际StepRequest在ai模块且AgentLoop会重新注入request.tools，故以TextGenerationParams的@Transient localPromptDrops携带当轮决定，AgentLoop仅对LlamaCppLocal的TOOLS标志保留空schema；原执行/审批恢复表保留。API的system字节、工具注入与请求体必须保持。
- Provider将两类省略提示与现有媒体提示合并为一段；预算优先用同名Ready模型真实窗口。TOO_LONG失败时才额外计原始system/schema/history，保留nCtx/input并显示未知为?；正常token/usage仍由模板真实计数决定。
- 线程为cores.coerceIn(2,6)，n_batch/ubatch512及CPU/F16保持，日志包含threads。已有local_llm_context_hint更新并共用，三语新增3key而非重复新增4key。没有KV量化、GPU、第二引擎或ChatToolFactory改动。
- 参考固定rikkahub-agent的ContextPlanner/Provider分请求预算与系统计数边界，不引入其量化/内存缩窗/懒加载。Kai/PalmClaw保留，不改脉搏调度。交付在artifacts/3.3.0-work.1/f020-supplement4-release-20261118，真机/UI/真实GGUF速度待维护者验证。
- 最终定向成功1分5秒；完整test/Release成功7分54秒，277套件1862项中1860通过、2缺语料跳过，含缓存复用。APK21,688,525 bytes，207/原签名/非debuggable/ARM64/原21图标/2703三语key/21JNI及16KiB ELF通过；源码相对补充三5增23改0删，根含DELIVERY，最终归档大小/哈希以包外JSON为准。

## 当前批次：F020补充三（2026-11-18，优先于历史状态）

- 固定3.3.0-work.1 / 207、DB34；按A/B→C→D/E/F实施，G独立。维护者最新要求覆盖任务书Debug口径，本轮只交ARM64 GitHub Release与含根DELIVERY的精简源码，不commit/tag/push/发布，不操作设备/账号或下载权重。旧Release不覆盖。
- 胶囊为页面内内容，禁止恢复Popup/写死高度；只一处按inputHeightPx定位，玻璃输入框底部对齐仍保留。
- nCtx不受availMem夹制；min(训练上限,用户设置,16384)及既有512地板保留。F16/默认16K不改；fileBytes/4热页与逐层KV数组只用于估算，createContext=0报MEMORY，TOO_LONG带真实nCtx/input。
- Model唯一新增chatTemplate:String?=null，自动/ChatML/Llama3/Gemma/自定义；无模板警告不拦加载，不擅自增加LFM预设。正常终局无正文或有效工具报EMPTY_OUTPUT，取消不抛；无界流与每token重解析保持。
- 视频直传仅Google或本地VIDEO输入模态，其他历史视频只改请求副本为[视频]。旧ModelAbility.VIDEO/UIMessagePart.Video不可删，去UI开关和标签但保兼容路由字段。
- 非聊天附件存FILES/uploads/日期，单个2GiB，重名不覆盖，200MiB以上进度与取消。无工作区先提示且不落盘、保文字草稿；Document.url以/开头、metadata记录workspace_id/size，不读取二进制全文、不进聊天附件备份、不改cleanupTempDirs。
- 为取消清半文件，允许FilesManager/WorkspaceFileSystem/SshWorkspaceBackend最小异常收尾，保旧文件；GGUF扫描只读有界metadata。不要照抄任务书不存在的路由/entry字段或把SSH的resolveFile(null)当文件不存在。
- 长按本地模型恢复默认供应商配置，手动模型卡编辑保留。仅values/values-zh/values-zh-rTW及原21身份图标；设备视觉/真实权重/升级验收未做时必须写待验。
- 本批全模块test与内部Debug检查成功4分22秒，最终按用户要求仅交Release（5分41秒成功）。去重1846项中1844通过、2缺语料跳过；ARM64 APK21,683,929 bytes，原签名/207/非debuggable/21原图标/三语2700key/21JNI及16KiB ELF核验通过，真机/权重待验。最终目录artifacts/3.3.0-work.1/f020-supplement3-release-20261118；源码8新增46修改，无删除，压缩包根含DELIVERY。

## 当前批次：合并3.3.0后实施F020（2026-11-17）

- 上游3.3.0固定eb33917e483aae1427db9cb10232642a640d2986，合并独立提交后才开始F020。合并阶段不出包；最终统一交付3.3.0-work.1 / 207、ARM64 GitHub Release APK、精简源码ZIP及根DELIVERY.md。无自动推送或发布授权。
- DB34保留fork表与工作区归属，33.json不可变。群组自动压缩统一上游全局入口；七个旧Group自动压缩字段按本次明确要求移除，JSON已配置ignoreUnknownKeys，手动压缩与分层摘要保留。
- F020以合并后的3.3.0/DB34为基线，旧任务书206/DB33口径作废。使用rikkahub-agent参考与固定llama.cpp v1.0.0，权重不随APK/源码分发。真实模型与设备功能未测试时必须如实写明。
- F020实现与完整JVM测试已完成：270套件1806项，1804通过、2项缺语料跳过；最终test有UP-TO-DATE复用。安装/模板流式/工具回放/取消/上下文及设置兼容有离线证据，不代表真实权重和手机验收。
- 最终交付仅ARM64签名Release与根含DELIVERY的精简源码，目录artifacts/3.3.0-work.1/upstream-f020-release-20261117/。可用-Prikkahub.abi=arm64-v8a限制本次构建，默认双架构支持仍保留；不构建Debug APK。
- llama.cpp指针固定b1b770d90d94cad9e9ea5b993bdbc383a522fb28，源码ZIP排除其实际内容，以.gitmodules及llama-cpp/native/llama.cpp.commit/README恢复；构建必须先补齐。F020保持工作区增量，不自动提交/推送/发布，不下载权重或操作设备/真实账号。
- 最终Release构建19分7秒成功；唯一ARM64 APK为21,633,765 bytes，207/原正式证书/非debuggable/三语/原图标/WASM/CRC及七个推理so的16KB对齐和20个JNI导出均通过。本批源码1871项含根DELIVERY、两个软链；最终ZIP大小和哈希只记包外核验文件。

## 当前源码同步准备（2026-11-17，3.2.0-work.3 / 206）

- 维护者要求“整理源码，给我命令，我来推送”，授权整理本地提交；覆盖下方构建阶段不commit的历史限制，远端推送、标签对齐和发布仍由维护者执行。
- 版本3.2.0-work.3/206、DB33，静默心跳、压缩去视频和报错本地化源码与silent-video-errors-release-20261116已核验交付一致。本轮只在AGENTS/FEATURES/DELIVERY补记同步状态，其余1819项不变；不重新构建或重复运行未变的产品测试。
- 已fetch及只读核对：origin/master与远端3.2.0-work.3标签均为11441abe5ad9261bb07d14ee60614e70a9af4967，实际仍为work.2/205。先普通推送新HEAD到master，再以该标签明确旧值的force-with-lease对齐work.3；不强推master、不改work.2或其他标签，不自动push/tag/发布。
- 新源码和同步审计放artifacts/3.2.0-work.3/source-push-preparation-20261117/，1822项含根DELIVERY、两个软链及权限；排除APK、artifacts、缓存、本机配置、签名私钥和参考仓库。原三个Release及旧源码ZIP保留，原测试与设备/真实模型待验结论不变。

## 当前增量：静默心跳、压缩去视频与聊天报错本地化（2026-11-16）

- 基线11441abe（3.2.0-work.2/205）；按同一上游递增为3.2.0-work.3/206，DB33。本包04-AGENTS与改前根文件字节一致，保留既有规则并追加本节。
- isSilentPulse仅扩展整条白名单，规范化两端空白及指定尾部标点；不得使用contains/startsWith。PulseRuntime的heartbeat、待审批与静默开关守卫、OK活动和通知路径不变；任务、监视器及短信轮不受静默影响。
- 默认心跳指令只增加不得用中文词替代标记的提醒；不迁移用户已保存的自定义文本。实施前阅读固定Kai TaskScheduler/HeartbeatPromptBuilder和PalmClaw HeartbeatService，保留两仓；不移植子串匹配、历史截断或超时。
- withoutVideoParts只在requestCompressionSummary调用前处理请求副本；保留原消息/其他附件、正常聊天视频校验与编码、群组纯文本压缩以及自动压缩入口。
- ProviderHttpException/ProviderResponseException保留五处HTTP及message-is-null原诊断；可空body使用toString保留原null文本。ErrorText在addError一次映射并挂原cause，取消仍提前返回，未知类型原样透出；addGenerationError视频分支与持久错误卡片不动。仅新增13key×三语，不改工具输出、重试策略、ChatError结构或卡片布局。
- 源码额外发现五个流式onFailure入口，非2xx也使用结构化状态码并保留原失败cause，防止默认流式聊天漏掉401本地化；2xx明确非SSE响应映射解析异常，无响应或正常SSE的网络异常保留原类型。详见DELIVERY中的任务书偏差及上游重套清单。
- 交付三个原签名GitHub Release及含根DELIVERY的精简源码ZIP，独立目录artifacts/3.2.0-work.3/silent-video-errors-release-20261116/；不自动commit/tag/push/发布，不操作设备或真实账号。验收按D1–D7、V1–V11、E1–E10逐项区分离线证据与设备待验。
- 2026-11-17核验：完整test任务图与assembleGithubRelease成功（12分40秒）；去重1747项中1746通过、1项既有PDF跳过，最终调用复用UP-TO-DATE报告，非全部重跑。三个206 APK的原签名/图标、ABI、三语、WASM及CRC通过；源码1822项含根DELIVERY，设备与真实模型仍待验。

## 当前源码同步准备（2026-11-13，3.2.0-work.2 / 205）

- 维护者要求“整理源码，给我命令，我来推送”，授权将本批读取闭环及配套台账整理为本地提交，覆盖下方构建阶段“不commit”的历史限制；远端推送、标签对齐和Release操作由维护者执行。
- 本轮不修改功能或重新构建APK。以heartbeat-prompt-read-release-20261113的205源码清单为准，只有AGENTS/FEATURES/DELIVERY补记同步状态，其他1812项内容保持一致；既有测试与C1/C4实机待验结论保持。
- 已fetch核对origin/master为152ad5208706f1261de5a688d40b5d8b848b069a，本地HEAD与其一致；远端3.2.0-work.2标签也指向该204旧提交。先普通推送HEAD到master，成功后以限定标签旧值的force-with-lease对齐work.2，不强推master，不改work.1。
- 新精简源码与同步记录放artifacts/3.2.0-work.2/source-push-preparation-20261113/，保留根DELIVERY、软链及权限；忽略APK/构建缓存/本机配置/签名私钥/artifacts/参考仓库。旧交付保留，origin继续使用SSH，不自动push/tag/发布或操作设备。

## 当前增量：心跳提示词读取闭环（2026-11-13，3.2.0-work.2 / 205）

- 依据维护者新附两份读取闭环修正单，只给既有 update_heartbeat_prompt 增加显式 action=read。3.2.0-work.1/204 的远端 master、标签已于本轮只读核对为152ad520，Release已正式发布；依同上游版本内递增规则，本批使用3.2.0-work.2/205，DB33。
- read从当前SettingsStore读取heartbeatPrompt，空白回落DEFAULT_HEARTBEAT_PROMPT，返回content/is_default/length；不读取人格或当轮任务指令，不截断文本、不trim、不写设置/回执/已读状态。读取重查主开关，旧注册工具也不能绕过关闭状态。
- prompt在schema中非必填；read必须显式传，省略action仍edit。写分支原样保留非空/4000字符、trim与两个开关校验；read/edit受主开关，rewrite还受子开关。描述要求写前先读，此为模型约束，不新增强制已读状态。needsApproval及Factory不改。
- PulsePolicy仅让本工具read绕过写回执，与原schedule_task list并列；edit/rewrite和其他写工具仍受原保护。供应商限制、调度/保活、UI确认保存、原图标、三语及数据库均保持。
- 改前参考固定Kai的HeartbeatTools/HeartbeatPromptBuilder与PalmClaw的HeartbeatGetTool/HeartbeatSetTool，采用读取当前存储和区分基础提示/当轮指令的边界，不拆工具或复制参考源码。参考仓库继续保留，详见参考台账。
- 沿用三个原签名GitHub Release APK与含根DELIVERY的精简源码ZIP，目录artifacts/3.2.0-work.2/heartbeat-prompt-read-release-20261113/；不commit/tag/push/发布或操作设备/真实账号。C1–C8自动验证与实机结果分开记录，C1/C4未实机验证不得标通过。
- 本批完整test与assembleGithubRelease已成功（新一次性Gradle进程，3分21秒）：254套件1720项中1719通过、1项既有PDF跳过；App930项本轮执行，其余模块复用未变化报告。两个工具套件14项通过；10文件增量/其余1805项保持、三个APK205版本/原签名/ABI/三语/图标/WASM核验通过，精简源码含1815项及根DELIVERY。C1/C4仍待实机。

## 当前源码同步准备（2026-11-13，3.2.0-work.1 / 204）

- 维护者最新要求为“整理源码，给我命令，我来推送”：授权整理并完成本地合并提交，远端推送由维护者执行。此要求覆盖下面历史批次“不commit”的限制；不自动push、移动远端标签、发布Release或操作设备。
- 将本轮上游3.2.0合并、脉搏八项及提示词编辑修正完整纳入本地提交，不改产品代码、不重新构建APK；产品内容以pulse-prompt-editor-release-20261113的已验证204清单为准。仅补充AGENTS、FEATURES和DELIVERY的源码同步状态。
- origin使用SSH；准备时远端master为8faae5d67042527355aebcfd1c62a0ae1c7f937d。远端3.2.0-work.1标签也指向这个旧提交，其版本实际为3.1.2-work.1/202；维护者需先推master，再用明确旧值的force-with-lease单独对齐该标签，不能强推master。
- 新精简源码和同步记录放artifacts/3.2.0-work.1/source-push-preparation-20261113/，根含DELIVERY，旧APK/源码保留。忽略artifacts、构建缓存、本机配置和签名私钥；两份参考仓库继续保留且不纳入产品仓库。

## 当前增量：脉搏提示词编辑体验（2026-11-13，Release）

- 当前目标 `3.2.0-work.1 / 204`，DB33；下面203章节是上一批历史。沿用三个原签名 GitHub Release APK 与根含 DELIVERY 的精简源码 ZIP，新目录 `artifacts/3.2.0-work.1/pulse-prompt-editor-release-20261113/`。保留未提交合并与旧交付，不commit/tag/push/发布、不操作设备或真实账号。
- PulseSettingsPage 两处编辑器传原始存储值，共用 `remember(stored)` 草稿；输入只更新草稿，确认才写对应设置，未改动时确认禁用。恢复默认只改草稿，允许空文本确认保存，不trim、不在UI回填默认值；接受外部修改stored时重置草稿，不加合并逻辑。
- 保留PulseRuntime空心跳提示词的默认指令兜底，PulseConfig字段/default、两份默认提示词、update_heartbeat_prompt工具及其开关不改。三语各加pulse_prompt_save，仍只支持英文/简中/繁中；原图标、数据库和前批合并功能保持。
- 改前已参考固定Kai的SoulEditor及PalmClaw的HeartbeatEditorSheet，采用编辑状态与存储分离，按本修正单显式确认，不照搬参考的空值回填、trim或自动保存。参考台账与本批DELIVERY记录采用边界；构建/测试结果和A1–A10静态证据独立于设备验收，未做真机粘贴验证。
- 当前增量完整test与assembleGithubRelease成功（4分21秒）；去重254套件1717项中1716通过、1项既有PDF跳过。App927项本次执行，其他模块UP-TO-DATE报告复用；44项静态核验通过，相对203其余1805个源码文件保持一致。三个APK204版本/签名/ABI/图标/三语/WASM核验通过，设备粘贴与真实心跳仍待维护者验收。

## 当前交付：合并上游 3.2.0 与脉搏八项修复（2026-11-13，Release）

- 本批为 `3.2.0-work.1 / 203`，DB33；基线 `8faae5d6`，上游标签3.2.0固定于 `e033a47d395fe57d16db2144069c3abdb7117547`。在 `merge/upstream-3.2.0` 合并，先通过 Release Kotlin 编译和完整 test，再实施脉搏修正。交付三个原签名 GitHub Release APK 与含根 DELIVERY 的精简源码 ZIP；不自动提交、tag、push或发布，不操作设备/真实账号。
- 保留上游按token比例的自动压缩、工具轮中途压缩、先压缩再收件箱、SessionActivity和Phone Use。Phone Use仅普通聊天且非DeepSeekWeb；群组/脉搏UI隐藏，Factory统一过滤模型归属和覆盖供应商。群组压缩保留成员配置与grp记忆桶；自动脉搏临时回复成功保存后才走同一个上游自动压缩入口，不创建另一套阈值/压缩器。
- 脉搏待回复判断忽略上下文检查点，仍识别真实用户消息和审批；schedule_task维持名称与默认create，追加list/update/delete，部分更新读取最新配置，时间变化重算并清lastSlot，完成回调不得复活已删除任务或覆盖新时间。
- PulseConfig保留旧小时字段，新增默认-1的分钟字段；运行时/状态/UI统一有效分钟，输入在失焦/Done校验保存，非法值保留原配置。任务详情只读、可选择完整提示词，滚动Column，不加编辑/保存。
- 脉搏选择器排除DeepSeekWeb，显式旧选择归一化清理，继承全局网页版显示警示；调度预检和请求前再拦截，不发请求、不启用60秒短重试、不消费任务槽位。聊天供应商与全局选择保持。
- 悬浮窗单独消费过滤后的任务流，getConversationJobs仍包括脉搏。脉搏前台服务使用独立MIN静默channel；普通聊天/群聊优先展示原channel通知。ChatNotificationManager脉搏更新/完成/失败直接返回，报告通知保留；WakeLock获取、续租和释放保持，不新增生成超时或休眠取消。
- update_heartbeat_prompt仅脉搏注册，仅写heartbeatPrompt，允许1..4000字符；edit默认、rewrite须两个开关。主开关关时保留子开关存储值且隐藏/禁用；仅本工具省略action默认edit，clipboard/memory仍须显式action。本工具的设置开关即授权，不扩大全局审批豁免，ask_user/SMS原规则保留。
- 三语仅English/简中/繁中，包括i18n目标配置；原21个launcher/About身份图标继续与既有基线一致，其余上游图标照常合并。保留F003本仓更新、F007 DeepSeek reasoning、F009工具边界、F012群组、F013浏览器与工作区归属。
- 修改前直接参考本机Kai `ed6a3e0c48e10de9e2852e939fa4531975352bff` 的TaskScheduler/HeartbeatPromptBuilder和PalmClaw `75a42aeda0e580ebad0de4a38c00c94146148366` 的HeartbeatService/CronTools。采用临时历史、原子部分更新和调度/通知分工，不复制源码或引入参考执行时限；参考仓库继续保留且不打进产品源码包。
- 验证：完整test和assembleGithubRelease成功，254套件1717项中1716通过、1项既有PDF语料跳过；Play重复报告不重复计数，缓存复用见交付清单。APK版本/签名/ABI/三语/原图标/WASM及源码归档分别核验。新目录 `artifacts/3.2.0-work.1/upstream-pulse-release-20261113/`；设备覆盖安装、通知/悬浮窗/Phone Use及真实模型自动压缩待维护者验收，不以静态检查冒充实测。

## 当前后续：F015 主界面用量与等待约束（2026-11-10，Release）

- 维护者指定 `3.1.2-work.1 / 202`，覆盖附件201/不改版本号。仍交三个签名 GitHub Release APK 与含根 DELIVERY 的精简源码 ZIP，新目录 `artifacts/3.1.2-work.1/f015-usage-wait-release-20261110/`；不提交/tag/push/发布或操作设备、真实账号，旧产物保留。
- PulseStatusRow 追加 compact=false，只有 ChatPage 主界面传 true；状态/sub/待执行渲染隐藏，用量与原动画、点击进入心跳设置不变。抽屉调用不改，心跳关闭仍显示主界面用量。
- 固定 PULSE_TURN_CONSTRAINT 放 system，自动触发仍为最后一条临时 user、不落库。维护者已明确授权例外于附件R2：ChatRequestFactory.createContext 仅对脉搏空参数补固定约束，覆盖手动发送、重新生成与恢复；ChatService与普通/群聊原系统文本不改。
- 禁止的是用shell等待未来时刻；明确允许短sleep轮询已运行进程，不加全局工具封锁、计时器或生成时限。不改DEFAULT_HEARTBEAT_PROMPT、用户人格、workspace_shell描述或任务调度。此为模型system提示约束，不宣称执行层硬拦截或真实模型已遵守。
- 改前复核固定Kai的HeartbeatPromptBuilder、TaskScheduler、Android ProcessManager及PalmClaw的HeartbeatService/CronTools；仅参考职责边界，不复制源码或替换调度器。测试/离线请求与设备截图、模型工具记录明确分开，后两项待维护者验收。

## 当前后续：F015 脉搏做梦与循环任务说明（2026-11-10，Release）

- 维护者已授权实施，仍为 `3.1.2-work.1 / 201`，交三个签名 Release APK 与根含 DELIVERY 的精简源码 ZIP；目录 `artifacts/3.1.2-work.1/f015-dreaming-release-20261110/`，覆盖附件“不附 APK”。不提交/tag/push/发布或操作设备、真实模型账号。
- PulseMemoryPage 两页签为记忆/做梦，复用 MemoryRepository、MemoryFile 路由和现有 MemoryConsolidationSection；后者仅 private→internal，函数体不改。自动整理新增持久化默认 false，最新 SettingsStore.update 只改 pulse 字段；普通助手设置不变。
- 任务书误认为传 __pulse__ 即能整理，但后台仅枚举普通助手、自动回复没有用户消息；维护者在指出差异后授权补齐。MemoryConsolidator 专用作用域解析包含脉搏 facade，查询与工具严格限定 __pulse__/PULSE_ASSISTANT_ID，不改通用 getAssistantById，不加入助手库。
- 脉搏整理视图将独立助手回复按轮识别，不添加持久化触发消息、不截断历史；待审批前停止推进，沿用时间戳进度、初次12轮回看/批次、重试、原自动阈值与空闲整理机制。此空闲整理不是生成超时；无生成时限约定保持。
- 自动结果成功 flush 后才通知整理器；静默未保存的回复不通知，待审批不通知，原 F009 DeepSeek Web 写入拒绝保持。重复持久化按回复ID合并，整理器按原进度去重。
- schedule_task 只改 description，参数/execute、PulseTask、PulseCron、PulseTaskRepository、PulseRuntime 和任务UI均不改。只新增四个三语 key，不加依赖、schema或新任务入口。Kai/PalmClaw固定参考复核及验收边界记录在 DELIVERY/参考台账。

## 当前后续：F015 闹钟独立开关、记忆与媒体输入（2026-11-10，Release）

- 版本仍为 `3.1.2-work.1 / 201`。维护者授权实施六项，沿用三个签名 Release APK 与根含 DELIVERY 的精简源码 ZIP；新目录 `artifacts/3.1.2-work.1/f015-alarm-memory-media-release-20261110/`。不提交/tag/push/发布、不操作设备或真实账号。附件“不附 APK”不覆盖维护者既有交付要求。
- `PulseConfig.enableAlarm=false` 是独立持久化开关，同时控制 toAssistant 的本地工具注册与 PulseToolPolicy；不改变 set_alarm 契约、风险、前台限制或 writes 回执守卫。旧配置没有此字段时关闭闹钟。
- 心跳开启即显示待执行区，空列表提供占位；抽屉固定今日文案，峰谷估算仅用当天保留的运行日志（上限仍200），不把近期跨天统计标成今日；设置页近期统计不变。
- 新 PulseMemoryPage 通过现有 MemoryRepository 读取 __pulse__ 文件桶，走现有 MemoryFile 编辑页；不依赖 AssistantDetailVM、不改记忆作用域或数据库。聊天/群聊继续使用各自桶。
- LocalWorkspaceId 在独立群聊宿主及聊天/脉搏内容分别提供，普通聊天使用当前会话有效助手的 workspaceId。Markdown 和图片消息共用既有安全路径解析；不放宽文件访问范围、不改变网络图片加载器。保留上一轮三处 root 坐标与玻璃参数。
- ModelAbility.VIDEO 仅末尾追加，无默认开启或猜模型名；视频开关放内置工具页，普通能力分段不重复显示。Google 原生音视频不受开关影响；非 Google 视频需显式开启，当前只接 Chat Completions 的 video_url。未接入的协议或关闭能力、编码失败均明确拒绝，不吞成空文本。AI层错误不含附件路径/编码内容，聊天显示三语常驻错误。
- 已先阅读固定版本 Kai SetAlarmTool/MemoryStore 与 PalmClaw MemoryTools；只参考系统 Intent 与数据作用域/错误边界，不移植参考存储或全局记忆设计。三语、原21身份图标、DB33、审批与F009边界、保活及无生成时限约定保持。

## 当前后续修正：F019 顶栏玻璃概率性偏移（2026-11-10，Release）

- 维护者确认尺寸正确；按新修正单消除跨帧窗口坐标依赖。顶栏、输入框统一用 `positionInRoot()`；宿主布局为无 padding 的 MATCH_PARENT ComposeView，玻璃布局只扣除宿主 padding。撤销上一批针对尺寸假设新增的 wrapContentSize/Row 测量，恢复原 Box 尺寸规则。
- 维护者既有“三个 Release APK 和源码”要求继续生效，覆盖附件“不附 APK”建议；版本固定 `3.1.2-work.1 / 201`。新包放 `artifacts/3.1.2-work.1/f019-root-coordinates-release-20261110/`，保留旧产物。不使用固定 dp 偏移、不加 `.size(48.dp)`、不改闹钟、依赖或玻璃参数。截图、20 次进出、键盘收放和 logcat 标设备待验，不提交/tag/push。

## 当前增量：F015 抽屉状态卡与白名单 + F019 闹钟与顶栏玻璃（2026-11-10，Release）

- 版本保持 `3.1.2-work.1 / 201`。维护者确认仍交三个 GitHub Release APK 与源码 ZIP，覆盖两批附件“不附带 APK”建议；沿用既有签名，根含 DELIVERY，独立 artifact 目录保留旧交付。不提交/tag/push/发布或操作设备。
- 抽屉用启用任务的存储 dueAt/nextAt 展示待执行列表，不解析 cron、不重排真实调度；最多三条，心跳任务排最后。运行/失败文字去参数，下一次与数量单独一行；今日用量及动画保持。移除抽屉五条日志，设置运行日志保留。
- 通知应用列表全选/反选均在 update 变换内读最新 whitelist，仅修改该字段，保留列表外包名及原有顺序；加载中/空列表禁用批量按钮，计数只算列表内。通知读取与收件箱判定不改。
- 闹钟工具 `set_alarm` 只创建系统闹钟/倒计时，参数严格校验，后台或系统 Clock 调用失败返回 `success:false`；不做查询、修改、删除或自建闹钟存储。实现参考 Kai 的 `SetAlarmTool` Intent 入口与 PalmClaw 的前台运行/失败反馈边界，未复制参考源码。
- 顶栏玻璃使用真实内容 Row 的 wrap-content 测量并保持窗口坐标口径，保留既有参数和所有按钮；没有加入固定偏移或全局固定尺寸。
- 不改 PulseConfig/PulseTask 字段、版本、依赖、DB33或原21身份图标；语言文案只更新 `values`、`values-zh`、`values-zh-rTW`。实际构建、纯函数回归、五种文字示例与设备待验以本批 DELIVERY 为准。任务包未含其引用的 HTML，本机亦未找到，不将文字夹具称为截图。

## 当前增量：F015 心跳指令与感知摘要（2026-11-10，Release）

- 维护者要求同号 `3.1.2-work.1 / 201` 出 Release，覆盖任务包及历史 Debug-only 口径。仅构建三个 GitHub Release（ARM64、x86_64、Universal），使用既有正式签名；交付精简源码 ZIP，根含 DELIVERY。旧产物保留，不提交/tag/push/发布或操作设备、真实通知/短信。
- 每轮自动触发均在请求末尾追加 synthetic user，systemInstruction 恒为 null；不改 ChatRequestFactory 的通用追加函数、runPulseTurn/persistPulseTurn 写入去重或严格静默判据，不截断历史。手动按钮仍只 runtime.trigger。
- 正常摘要按短信事件或实际感知工具历史判断，不能仅看开关；已有感知历史继续保护。短信摘要只含数量，发件人数打码前去重；仅发现元数据不写“已读取正文”。失败时若可能已读感知数据，仍隐藏异常原文与报告。
- 不改 PulseConfig、依赖、DB33、版本及原身份图标；只增加三语文案。Kai/PalmClaw 固定参考、具体偏差、自动验证与待维护者设备请求日志/行为验收均记本批 DELIVERY，不把离线请求夹具冒充实际设备日志。

## 当前增量：F015 包 11、12 感知层（2026-11-10）

- 版本继续 `3.1.2-work.1 / 201`。交付 ARM64 GitHub Debug 与精简源码 ZIP（含根 DELIVERY），旧包不覆盖；不 Release/commit/tag/push/设备或真实短信操作。
- 三个感知工具仅脉搏注册，各自默认关闭，独立于 enableInformation；供应商过滤先于 PulsePolicy，不能恢复 F009 拒绝的能力。读取为现有 L0_READ，send_sms 必须所有档位均确认，保留 ask_user 的 HITL 强制审批。
- 通知仅内存、白名单外不存正文，撤销后旧内容不可恢复；工具完整序列化结果 ≤4000 字符。短信验证码先检查完整正文再截断，个人号码打码；轮询只查询 ID/address，首次种水位、升序分批，所有退出与重排均考虑轮询。
- 自动轮次 AwaitingApproval 是有效结果，持久化卡片；待审批阻止新自动轮次。恢复执行用回复节点标识绑定回执。感知相关历史不复制到报告/日志摘要；脉搏通知预览使用通用文字。
- 有效租约与业务重放条件分开：短信 claim 不重放，也必须在共享租约到期时安排唤醒，否则重启后会阻止其他轮次却没有恢复闹钟。
- 设置开启即引导权限；拒绝不回弹开关，返回只刷新不重复跳转。数据仍在原会话历史中，可能发至供应商/搜索/导出/备份，文案不能承诺绝不落盘，也不能保证规则识别所有验证码。
- 仅 READ_SMS/SEND_SMS + 通知使用权，不加 RECEIVE_SMS/QUERY_ALL_PACKAGES/无障碍；Manifest 复用既有 queries。DB33、原应用身份图标和三语不变。测试和设备待验以最新 DELIVERY 为准。

## 同日后续：玻璃与页面回归修正（2026-11-09，含第二轮强度回调）

- 仍为 `3.1.2-work.1 / 201`，交付新的 ARM64 GitHub Debug 与精简源码 ZIP（根含 DELIVERY），旧包不覆盖；不 Release/提交/tag/push/设备操作。最终验证和路径见 DELIVERY 顶部。
- 原生宿主两公开 slot 不变，内部 source 只含背景/消息和等高顶栏占位；inputContent 是透明全屏前景，放真实顶栏/输入，动态 addView 后 bringToFront。前景空白处不加指针处理。每模式最多 input/left/right 三个区域，群聊三个 action 共用一个胶囊。
- 第二轮按维护者新修正单将四处顶栏参数统一为 tint 0.16 / blur 2dp / refraction 0.60，覆盖群聊两处和聊天/脉搏共用两处；替代上一轮 0.08/8/0.22。原生无描边，模糊保留描边；输入保持 0.18/0/1。Surface 透明判断与 Haze 统一读取 effectiveDisplaySetting，描边仍按 forceLiquidGlass 判定。bounds 即使透明也缓存，alpha≤0.01 removeView；配置仅变化时刷新；不可用统一 BLUR 渲染副本，不写回设置、不动 liquidCompatMode。验证须先滚动消息列表：列表顶部透明、无顶栏玻璃是既有行为。
- 系统检查与修复记录在 docs/ui-regression-audit-20261109.md；保留群聊收藏接线、可空操作语义、实时音量键设置、附件行计数和可滚动错误卡片。静态扫描与 JVM 不能代替真实触摸/渲染验收。

## 当前工作批次（2026-11-09，3.1.2 合并与 F015/F018）

- 目标版本固定为维护者指定的 `3.1.2-work.1 / 201`，覆盖任务包202。上游合并提交 `18c372d5`（父：`4b336d85` + `fe5a28f9`）；F015修正与F018为未提交增量。不再 commit/tag/push/发布；仅交付 ARM64 GitHub Debug APK 与精简源码ZIP，根 DELIVERY.md 必须随源码。
- `Settings.init == true` 表示占位/尚未加载，`awaitLoaded()` 等待 `!init`。任务书两处相反解释作废，服务不能在占位期间按默认关闭值停掉，runtime须在加载完成后响应配置变化。监听键包括 init 和 pulse。
- F015工作区自动幂等恢复/创建、默认英文名Pulse、模板只补缺；不自动安装Linux。安装使用现有工作区详情页；未装Linux时文件工具可用，Shell及命令监视器仍须READY。独立工作区工具审批UI撤下，磁盘列保留；全局三档与越界保护、HITL保留。
- 脉搏设置五Tab、间隔1–240分钟（默认30）、监视器仍10–240；峰谷默认关闭，各时段独立单价/星期/跨天范围，重叠禁存、未覆盖只提示。峰谷按最近200条runLogs估算，非峰谷保持今日汇总。新字段均有默认值，DB保持33且schema不变。
- F018字段须同时接Settings、PreferencesStore键和SettingsFields映射，不能只加JSON字段；0必须能持久化。群聊的Group.compressKeepRecent保持原样。
- 保留最初21个launcher/about身份图标、三语、F006原生液态三区域与透明时GONE。未做设备、真实账号或UI实测；构建、测试与Lint实际结果以根DELIVERY本批记录为准。

## 上一批（2026-11-06，已构建待维护者设备验收）

- 基线版本为 `3.1.1-work.3 / 201`。F015 阶段 A+B（含补充二、补充三）与 F009 补充六源码已完成；交付 ARM64 GitHub Debug APK 与精简源码 ZIP。实际构建和校验结果见 `DELIVERY.md` 顶部，不提交、不打 tag、不推送或发布。
- F015 阶段 B 包 10/7/8/9：脉搏专属工作区和六份不覆盖已有文件的模板、最多 20 个监视器（每轮最多 5 个采样）、通知/失败报告/活动列表、token 成本估算与 200 条运行日志。
- 心跳提示只在自动轮次作为 synthetic system 注入；未回复用户消息时跳过且 60 秒后重查。未恢复生成超时、休眠取消、5 分钟空闲停止或 2 小时上限。
- F009 自定义工具总开关与 9 个能力开关默认关闭；总开关开启需逐字确认，能力继续经过工具注册、协议/输出校验、本地预检和提示词。总开关关闭时保持原 DeepSeek Web 只读白名单。
- 已重新核对 Kai 与 PalmClaw 固定参考版本及既有采用范围，参见 `docs/f015-keepalive-reference-review.md`。语言资源仅有 `values`、`values-zh`、`values-zh-rTW`；本轮未操作设备、提交、推送或发布。

## F015 包 0 当前约定（2026-11-03，覆盖任务包原 watchdog 方案）

- 维护者在审阅任务包后明确取消全部应用层生成时限：删除旧 20 分钟 watchdog 和休眠判定，也不新增 5 分钟空闲 / 2 小时清醒上限。对应检查 timer、GenerationActivity 和进展 touch 一并移除；正常完成、手动取消、真实异常及 Android 前台服务生命周期仍正常收尾。
- 本批只补齐生成期 WakeLock：5 分钟有界租约、60 秒续租，未前台或没有活动生成时不续；最后任务结束、onDestroy、onTimeout、stopService 必须清理回调并释放锁。保留非引用计数及重新获取过期锁的处理。续租不得变成生成超时或常驻空闲保活。
- 版本按维护者指定进入 `3.1.1-work.3` Debug；versionCode 暂保持 201，正式发版时再递增。本批只交付 ARM64 Debug APK、精简源码 ZIP 和根 DELIVERY，不构建 Release，不自行 commit/tag/push/发布，不操作设备。
- 不加入 PULSE 模式/UI、Alarm/WorkManager、权限引导或前台恢复功能。common/RequestTiming、UI 耗时显示、工具审批、DeepSeek 只读边界、数据库、原应用身份图标与三语资源保持不变。过时的超时语言 key 保留，但不再被生成流程引用。
- 新增 GenerationWakeLockRenewal 的无 Android 依赖回调调度测试；删除只验证已废弃 watchdog 的测试，不保留“睡醒立即取消”的旧断言。验证结果及实机待验项见本批 DELIVERY。
- 后续参照 Kai 和 PalmClaw 的固定版本复核：保持生成与页面生命周期独立，续租入口改为幂等、首轮立即持锁，重复任务状态更新不推迟下一次续租；释放旧锁异常不跳过重新获取。参考路径、commit 与采用范围见 `docs/f015-keepalive-reference-review.md`；本包不引入常驻服务、自动重启或心跳调度。
- 参考复核后的 ARM64 Debug 构建通过；App 719、Workspace 72、Common 9，共 800 个用例通过（续租专项 11 项），0 失败/错误/跳过。新批次以根 DELIVERY 最新记录为准，不复用初版 APK 冒充新实现。实机息屏和持锁续租仍待维护者验证。

## F017 当前约定（2026-11-02，优先于历史版本和 Debug-only 交付口径）

- 最新依据为维护者的 `RikkaHub Work-F017工作区Rootfs改造-20261102(1).zip`（v2.3）。版本 `3.1.1-work.2 / 201`；维护者要求 Release，覆盖附件 Debug 建议。交付三个 GitHub Release APK、精简源码 ZIP 和根 DELIVERY；不提交、tag、推送、发布或操作设备。
- 默认 Ubuntu 26.04、Debian 13、Alpine 3.24；索引固定 raw → jsDelivr，复用 Ktor，文件缓存先显示后刷新。保留 min/base/dev 原 token 与 arm64/amd64；无版本 ID 不追加连字符。缺 URL/SHA 的条目不可用。最新 v2.1 兜底规则优先于旧 A7：全无索引时默认项可走原始 URL，明确标未校验，代理下载必须有校验值。
- 不在 App 自动装基础包。安装保留旧环境至新环境验证和配置成功；校验失败换源；配置失败、取消和 staging rename 失败均回滚。清理不能跟随 rootfs 软链；不改 isUsableRootfs 判据。
- 本地确认文案按双架构及回滚事实修正旧 ARM64-only/失败清空文字，其余说明保留；无不再提示。来源/校验状态只展示本次会话记录，不写数据库或伪造镜像标识。
- 上游永久重套：RootfsInstaller、RootfsPatcher、WorkspaceManager、Workspace、WorkspaceRepository、WorkspaceDetailVM/Page、RepositoryModule/ViewModelModule 和三语资源；保留新增 rootfs/ 包、RootfsPickerSheet/VM/LocalInstallDialog。ProotShellRunner 挂载表无需改动且本批未改，不可为重套说明擅自改它。
- 只保留 values/values-zh/values-zh-rTW，不动 jniLibs、Room/schema、files 和路径解析、F004/F009、群组归属、原 launcher/about 图标。自动测试与真实包主机解压不能标为 Android PRoot 实机通过；P0 apt/apk、UI 和覆盖安装待维护者验收。

## Project Overview

RikkaHub is a native Android LLM chat client that supports switching between different AI providers
for conversations.
Built with Jetpack Compose, Kotlin, and follows Material 3 Expressive (MD3 Expressive) design language.

## Design Language

The UI follows Material 3 Expressive. New and reworked screens should match it rather than the older baseline
Material 3 look (cards with dividers, plain forms).

- The app theme is `MaterialExpressiveTheme` (app/src/main/java/me/rerere/rikkahub/ui/theme/Theme.kt); prefer the
  expressive variants of components, shapes (`MaterialShapes`), emphasized typography (e.g. `titleSmallEmphasized`)
  and motion from `androidx.compose.material3` over hand-rolled equivalents.
- Settings-style and form pages use segmented groups via `CardGroup` (
  app/src/main/java/me/rerere/rikkahub/ui/components/ui/CardGroup.kt) instead of a card with dividers.
- Favor larger corner radii, filled/tonal containers, and whole-row click targets.

## Build, Test, and Development Commands

```bash
./gradlew assembleDebug          # 构建 Debug APK
./gradlew test                   # 运行所有模块的 JVM 单元测试
./gradlew lint                   # 运行 Android Lint
./gradlew spotlessApply          # 用 ktlint 格式化相对 origin/master 改动过的 Kotlin 文件
./gradlew spotlessCheck          # 只检查格式不改文件
```

## Module Structure

- **app**: Main application module with UI, ViewModels, and core logic
- **ai**: AI SDK abstraction layer for different providers (OpenAI, Google, Anthropic)
- **common**: Common utilities and extensions
- **document**: Document parsing module for handling PDF, DOCX, PPTX, and EPUB files
- **material3**: Material color utility extensions used by the app UI
- **ui**: Reusable Compose UI components that do not depend on app logic
- **search**: Search functionality SDK for multiple providers (Exa, Tavily, Zhipu, Bing, Brave, SearXNG, and others)
- **speech**: Speech module for TTS and ASR implementations
- **web**: Embedded web server module that provides Ktor server startup function and hosts static frontend build files (
  built from web-ui/ React project)
- **workspace**: Sandboxed per-workspace file system and shell execution environment exposed to the AI as tools.

## Concepts

- **Assistant**: An assistant configuration with system prompts, model parameters, and conversation isolation. Each
  assistant maintains its own settings including temperature, context size, custom headers, tools, memory options, regex
  transformations, and prompt injections (mode/lorebook). Assistants provide isolated chat environments with specific
  behaviors and capabilities. (app/src/main/java/me/rerere/rikkahub/data/model/Assistant.kt)

- **Conversation**: A persistent conversation thread between the user and an assistant. Each conversation maintains a
  list of MessageNodes in a tree structure to support message branching, along with metadata like title, creation time,
  update time, pin status, chat suggestions, optional conversation-level system prompt, and prompt injection bindings.
  Once a conversation is persisted it also holds a `ConversationConfig` snapshot (chat model, reasoning level, search,
  MCP servers, workspace, skills) taken from the assistant; from then on chat-page changes to those settings stay on
  the conversation, and code should read them through `Settings.getAssistantOf(conversation)` /
  `Settings.getChatModelOf(conversation)` instead of the assistant directly. Once loaded, the in-memory
  `ConversationSession` is the single source of truth: change a conversation through `ChatService` (which applies
  `session.update { latest -> ... }` and then `flush()`), never by saving a whole `Conversation` snapshot or one read
  back from the database; deleting also goes through `ChatService` so a running generation cannot re-insert it. (
  app/src/main/java/me/rerere/rikkahub/data/model/Conversation.kt,
  app/src/main/java/me/rerere/rikkahub/data/model/ConversationConfig.kt,
  app/src/main/java/me/rerere/rikkahub/service/ConversationSession.kt)

- **UIMessage**: A platform-agnostic message abstraction that encapsulates chat messages with different types of content
  parts (text, images, documents, reasoning, tool calls/results, etc.). Each message has a role (USER, ASSISTANT,
  SYSTEM, TOOL), creation timestamp, model ID, token usage information, and optional annotations. UIMessages support
  streaming updates through chunk merging. (ai/src/main/java/me/rerere/ai/ui/Message.kt)

- **MessageNode**: A container holding one or more UIMessages to implement message branching functionality. Each node
  maintains a list of alternative messages and tracks which message is currently selected (selectIndex). This enables
  users to regenerate responses and switch between different conversation branches, creating a tree-like conversation
  structure. (app/src/main/java/me/rerere/rikkahub/data/model/Conversation.kt)

- **Message Transformer**: A pipeline mechanism for transforming messages before sending to AI providers (
  InputMessageTransformer) or after receiving responses (OutputMessageTransformer). Transformers can modify message
  content, add metadata, apply templates, handle special tags, convert formats, and perform OCR. Common transformers
  include:
  - TemplateTransformer: Apply Pebble templates to user messages with variables like time/date
  - ThinkTagTransformer: Extract `<think>` tags and convert to reasoning parts
  - RegexOutputTransformer: Apply regex replacements to assistant responses
  - DocumentAsPromptTransformer: Convert document attachments to text prompts
  - Base64ImageToLocalFileTransformer: Convert base64 images to local file references
  - OcrTransformer: Perform OCR on images to extract text

  Output transformers support `visualTransform()` for UI display during streaming and `onGenerationFinish()` for final
  processing after generation completes.
  (app/src/main/java/me/rerere/rikkahub/data/ai/transformers/Transformer.kt)

## Internationalization

- String resources are usually located in `app/src/main/res/values*/strings.xml`; feature modules such as `search`
  may also maintain their own `values*/strings.xml`
- Use `stringResource(R.string.key_name)` in Compose
- Page-specific strings should use page prefix (e.g., `setting_page_`)
- If the user does not explicitly request localization, prioritize implementing functionality without considering
  localization. (e.g `Text("Hello world")`)
- For `locale-tui` operations, use the `locale-tui-localization` skill.

<!-- ============================================================
     ⬇️ 以下为 rikkahub_work（个人 fork）追加的约定，上游原文到此为止。
     合并上游新版本时：若上游更新了上方内容 → 取上游版本；
     下方区块（BEGIN..END 之间）永远保留我们的版本。
     若上游新增了 AGENTS.md 段落 → 追加到 END 标记之后。
     ============================================================ -->

<!-- ==== BEGIN rikkahub_work fork section ==== -->

# RikkaHub Work — 本 fork 的开发约定

> ⚠️ **上方是上游原文，以下才是本 fork 的规则。冲突时以本区块为准。**
> 维护约定：**每次开工前先读本文件**；每次发版后回来更新「当前状态」段。

---

## 一、项目定位（先理解这个，再动代码）

- 这是 **`rikkahub/rikkahub` 的个人非官方 fork**，仓库 `ziwa0213-crypto/rikkahub_work`（公开）。
- 包名 **`me.rerere.rikkahub.plus`**，独立签名，**可与官方版共存安装**。
- 许可证 **AGPL-3.0** → **任何修改版本都必须显著标注改动**。`CHANGES.md` 是**硬性合规要求**，不是可选动作。
- **上游不收新功能 PR** → 定位是**长期自维护 fork**。因此一切改动都要满足三条：
  1. **尽量小**；2. **可回滚**；3. **下次同步上游时容易重新套用**。
- 🔴 **这是人类工程师写的成熟工程**（1384 文件 / 13 模块 / 204 个测试 / Koin 依赖注入 / Room 迁移）。
  **顺着它的设计走** —— 不重写、不"顺手优化"无关代码、不引入与之格格不入的新范式。
  能复用现成设施就复用（例：品牌图标识别已有 `computeAIIconByName()` 覆盖 60+ 品牌，`assets/icons/` 已有 54 个 SVG）。

---

## 二、🔴 铁律（违反其中任何一条 = 事故级后果，动手前逐条自检）

### R1 — 数据模型字段：不可删、不可改名、不可改类型、不可改默认值

涉及 `ProviderSetting` 及其子类、`PreferencesStore` 内的枚举与字段、`Settings` 全部字段。

**原因**：这些用 kotlinx.serialization 存在 DataStore 里。老用户的持久化数据**遇到缺失字段会反序列化失败 → `Settings` 崩溃 → 用户全部配置与 API Key 丢失**。

- ✅ 新增字段 → **必须带默认值**。这是安全的，老数据零迁移。
- ✅ 废弃的枚举值 / 字段 → **保留但 UI 不显示**（例：`BackgroundEffectType.GLASS` 就是这样保留的）。
- ❌ 绝不给既有字段改 `@SerialName`。
- ❌ 绝不把 `Boolean` 字段改成 `enum`（老数据是 `true`/`false`，改成枚举必崩）。
- ⚠️ **不要盲目照抄同文件里的 `@Transient`**：`ProviderSetting` 里 `builtIn` / `description` / `shortDescription` 带 `@Transient` 是**故意不序列化**的；你新加的配置字段**不能**跟着加，否则配置永远不落盘。

### R2 — 不得改动既有工具的参数 / 输出契约

例：`calendar_query` 的输出字段是 `id`，**不许**"顺手统一"成 `event_id`（上游两个工具本就不一致，那是既有事实，不去"修"）。

### R3 — `api.rikka-ai.com` **绝对不能改**

它是 `RikkaHubAPI` 的 **baseUrl（功能性 API）**，**不是**品牌残留。
（`updates.rikka-ai.com` 是更新检查，已由 F003 改造；`docs.rikka-ai.com` 是"官方使用文档"跳转，保留。）

### R4 — 更新检查相关（F003 定型）

- 检查本仓 `github.com/ziwa0213-crypto/rikkahub_work/releases/latest`，**只读** `tag_name` / `body` / `published_at`。
- 点击卡片 → `CustomTabsIntent` 跳**发布页**；**不做应用内下载/安装**；**网络失败必须静默**（不弹错误卡片）。
- 🔴 **`/releases/latest` 只返回非 prerelease 的 Release** → 发布时**绝不勾 Pre-release**（一勾就静默失效 404）。

### R5 — F007 补丁必须保留

`ChatCompletionsAPI.kt` 里 DeepSeek 方言强制回传 `reasoning_content` 的逻辑**是必要的、上游至今未修**（上游 issue #1587 仍 Open）。

- `ProviderSetting.includeHistoryReasoning` 的**字段名与默认值不得改动**。
- `providerSetting.includeHistoryReasoning || (isDeepSeekDialect(host, modelId) && hasTools)` 这个表达式**不得简化为无条件强制**（部分 OpenAI 兼容端点收到 `reasoning_content` 会报错）。
- `hasTools` 的判据**必须与装配 `tools` 的守卫逐字一致**。

### R6 — F004 审批：`ask_user` 的 `needsApproval` 恒为 `true`

`AskUserTool.kt` 的 `execute` 实现**本身就是 `error("...should be handled by HITL flow")`** —— 它根本不走普通执行路径。

- 它靠 `needsApproval = true` 被拦在 `Pending`，再由 UI 的 HITL 流程接管。
- 🔴 **任何审批档位（含"完全允许"）都不得把它改成 `false`** —— 改了就是一问就崩。
- 实现上要有 **HITL 白名单**，优先级高于所有档位。

### R7 — Compose 渲染：不要用 `CompositingStrategy.Offscreen` + `BlendMode.Clear/DstOut`

**上游 2.5.4 修「思考步骤图标黑块」的改动，正是移除 `CompositingStrategy.Offscreen` + `BlendMode.Clear`。** 上游注释原文：

> 离屏层过大时部分设备会退化，节点区域被清成黑块。

- 需要"挖洞/环形遮罩"时 → 用 `Modifier.clip(GenericShape)` 内圈**反向缠绕**（NonZero 规则形成真正的洞）。
- ⚠️ `minSdk = 26`，但 `Modifier.blur` 依赖 `RenderEffect`，**API 31 以下静默失效**。**不要为效果去抬高 minSdk**，接受差异即可。

### R8 — 审批模式的升级方向不可逆

`Partial` 档的合成规则是 **OR（只能升级、不能降级）**：
`tool.needsApproval(args) || requiresApprovalInPartial(name, args)`

某些工具按**参数**决定要不要确认（如 `clipboard_tool` 的 `action`、`memory_tool` 的 `action`），覆盖它会削弱既有安全逻辑。

- **"降级"（让某工具不再确认）必须改在源头**（工具自己的 `needsApproval`），**不能在模式层做**。
- **未登记的工具默认落 L3（需要确认）** —— 漏登记若默认放行 = 静默的安全事故。

### R9 — 仅桌面应用图标与关于页应用标志固定，其余照常同步

- 维护者于2026-10-21澄清：Debug/Release仅固定两处的应用身份图标——桌面/系统显示的应用图标，以及关于页展示的那一个应用标志，均保留最开始的版本。**不是停止同步全部图标或上游更新**；其他图标、界面和功能仍按既有合并范围与fork约定正常同步。
- 不可变图标基准：`643191229dcbeb4972e3772986818605633ace92`中的`app/src/main/res/mipmap-*/ic_launcher*`，共21文件（五种密度各4个PNG及adaptive XML）。已逐文件核实与合并前备份`backup/pre-3.1.0-work1-20261021`（`12a6ed24356889a024eca2190c208294d6a38b65`）一致。
- 合并上游时，仅保留这套应用图标的普通、foreground/background、monochrome及adaptive配置，不只保留其中某个PNG；构建前对照基准逐文件核验。当前`SettingAboutPage.kt`通过`R.mipmap.ic_launcher`读取同一套资源，须保持关于页应用标志与桌面图标一致；若上游改成独立资源，也只固定该应用标志的图像，不冻结整个关于页。
- **继续正常同步**其他图标（供应商品牌、工具、导航等）、加载动画和界面/功能更新；不因本条回退关于页的布局、交互或动画，也不扩大为全局图标资源目录禁更。
- **落实状态（2026-10-23）**：阶段二构建前仅恢复20张PNG，adaptive XML原本未变；21个源文件匹配基准，最终APK的20张PNG像素及adaptive三层引用均已核验。既有v3 Debug未改，不能把该旧包误称为已恢复图标；其他图标/页面不受此回退影响。

---

## 三、版本号规则（权威文件：见「文档来源」中的《版本号规则》）

**命名 = `上游版本号-work.N`**（例：`2.5.5-work.1`）

| 场景 | 做法 |
|---|---|
| 同一上游版本内又发一版 | N 递增（work.1 → work.2） |
| 跟进到新的上游版本 | **N 归 1** |
| 不跟进该上游版本 | **不动 versionName**，仅在发 Release 时递增 |
| 后缀 | 固定 `work`（**不是** `plus`；仓库早已改名 `rikkahub_work`） |

- **`versionCode` 与 versionName 解耦**：它是严格递增计数器，**每次发版 +1**。
  🔴 不要让它"编码" versionName（如 2.5.5 → 250500）—— N 递增时核心号不变，会卡死。
- **实际写在哪**：`app/build.gradle.kts` 第 29–30 行。
- **Release tag** = versionName 且**不带 `v`**（如 `2.5.5-work.1`）。
  🔴 **绝不能拿 versionCode 数字当 tag** —— 比较器把 `192` 解析成 core `[192]`，而 `2.5.5-work.1` 是 `[2,5,5]`，`192 > 2` → **永远误报有更新**。
- 🔴 **tag 的核心号必须大于已装 versionName 的核心号**（例：已装 2.5.5 时，发 `2.5.4-work.5` 永不提示更新）。
- 🔴 **versionCode 必须大于已发布的最大值**（目前已发布到 **196** = `2.5.6-work.3`；`2.5.6-work.4 / 197` 为本地批次，未发布；当前本地目标为 `2.5.6-work.5 / 198`。若 work.5 正式发布，下一正式版至少为 **199**）。

---

## 四、改动纪律

1. **提一个做一个**，需求驱动，不做"顺便的改进"。
2. 每处改动都要能回答：**怎么回滚？下次同步上游时怎么重新套用？**
3. **我们的功能必须同时提供简体中文 / 英文 / 繁体中文三份字符串**
   （上游 AGENTS.md 写的是"未明确要求就不做本地化"——**那条不适用于我们的功能**，我们三个 `strings.xml` 都要改）。
4. **两处台账必须同步更新**：
   - `CHANGES.md` —— **用户可见的行为变更必须写明**（AGPL 合规）。若该版本确实无行为变更，才可写"无"。
   - `FEATURES.md` —— 记录改动文件、commit hash、回滚命令。
5. **同一文件的多处编辑必须串行**（并行编辑会互相覆盖，这是踩过的坑）。
6. 提交前跑 **`./gradlew test`**；改数据模型/持久化时尤其不能跳过。
7. **撤销/删除前列清“要删”和“不得连带删除”**，并核对上下游调用链。删除 F009 供应商跳转链接时，必须保留能力拦截、`ChatError` 构造与发送、`ErrorCardsDisplay` 挂载、`autoDismiss` 字段与判断，以及上游 `CheckFastModelSettings` 分支；不得把“删除入口”理解为“删除报错功能”。

---

## 五、当前状态

> 当前目标以文件开头F023批次为准：3.3.0-work.2 / 208，DB34，本地模型永久下线。下方条目仅作历史记录，不覆盖当前授权。

- **当前开发目标**：`3.1.0-work.1 / 199`，固定上游3.1.0标签的合并尚未提交。阶段二修正和阶段三①组员库保留；阶段三②恢复群组列表、配置及五个子页，群聊界面仍待包③。继续暂时归一为CHAT，到包③解除。每批交付结果以末尾最新段与对应DELIVERY为准；全量App旧测试、玻璃实机和真实登录仍有未验项目。不Release、不commit/tag/push/上传、不操作设备或真实账号。

- **上游基线**：**2.5.6**（2026-10-01 17:55 北京发布）；2.5.4 / 2.5.5 我们**未单独出包**，改为两版一次合并（见 `发布准备/上游合并指引·2.5.4+2.5.5.md`）
- **已交付功能**：F001 日历删除 / F002 记忆分组 / F003 更新源改造 / F004 工具审批模式 / F005 关于页精简与品牌本地化 / F006 液态玻璃 / F007 思考模式推理回传修复 / F008 加载动画个性化 / F009 DeepSeek Web / F010 记忆迁移多选 / F011 随想搜索。F012 一期及二期 A/B/C/D/C+1/E/F、共用 Rootfs 回退及群内昵称/头像已实现；2026-10-14 维护者已发布三个签名 Release。F013/F014、DeepSeek/AnySearch 搜索、后台生成超时与 F013 补充五至七已并入本地 work.5 批次；设备、真实站点和真实搜索验收仍由维护者执行，不能因编译或打包标为实测通过。
- **F006 验证状态**：方案乙修复后，维护者提供的《本次推送清单·2.5.6-work.3》确认2026-10-12实机压测通过：A崩溃回归（进出聊天页/旋转/切换会话各20次）、C性能（帧率/发热/耗电）、D兜底（旧glass配置不崩、默认模糊）。原Phase 0原型复核项已归档；这是维护者反馈，本轮未操作设备，未提供可复用的帧率/功耗原始测量值。
- **已发布版本**：`2.5.3-work.1`(188) → `.2`(189, 预发布) → `.3`(190) → `.4`(191) → `2.5.5-work.1`(192) → `2.5.5-work.2`(193) → `2.5.6-work.1`(194) → `2.5.6-work.2`(195) → **`2.5.6-work.3`(196)**（2026-10-14 10:11北京时间正式发布，GitHub API已核实非草稿、非预发布，三个资产名/大小/SHA-256与本地交付一致）
  · `2.5.6-work.3 / 196` 源码同步记录（历史）：该源码提交以远端master `6b7f8ee7` 为父提交并保留README更新；当前已发布状态仍以此版本为准。
- **当前本地待发布包**：`2.5.6-work.5 / 198`（work.4/197 未发布）。本地三个签名 Release APK 与 1924 文件源码 ZIP 已核验，位于 `artifacts/2.5.6-work.5/F013-browser-cookies-desktop-release-20261020/`；不生成 Debug、不提交、不打标签、不推送或上传 GitHub。公开发布状态仍为 `2.5.6-work.3 / 196`。
- **当前推进**（2026-09-30）：
  1. ✅ **已合并上游 2.5.4 + 2.5.5**，并保留 F007、F005 删除项。后续语言按维护者决定仅英文/简中/繁中，阿拉伯语不保留。详情仍见：`发布准备/上游合并指引·2.5.4+2.5.5.md`
     - 真冲突仅 **12 个文件**，其中 3 个需人工判断：`ChatInput.kt` / `PreferencesStore.kt` / `libs.versions.toml`
     - F007 补丁**已实测可干净套到 2.5.5**（`f007_on_2.5.4.patch`，无需重做）
     - ⚠️ **最大风险**：`haze 2.0.0-rc02 → 2.0.0`，影响 F006 的「模糊 / 兼容」两档 → **必须实机看效果**
     - ⚠️ 11 个 F005 已删文件（赞助/QQ/Discord/ja/ko-rKR/ru）上游仍保留 → **合并后必须重新删除**
  2. ✅ **已在 2.5.5 基线上实施 F008**：按供应商配置、品牌优先匹配、可折叠入口、旧兔子与全局开关 UI 下线。依据：
     `任务书/任务书·F008 加载动画个性化.md`
     + `任务书/任务书·F008 补充·旧加载动画下线与入口迁移.md`（删全局开关 UI + 删兔子）
     + `任务书/任务书·F008 补充二·入口落点与匹配链.md`（🔴 **入口落点修正为 `ProviderConfigure.kt`；匹配改为品牌优先；入口为可折叠行**）
     优先级：**主任务书 < 补充 < 补充二**。只读主任务书会做出「保留兔子 + 落点错误」的实现。
     - ✅ **2026-09-30 已修正并发布**：缺陷（切换模型后动画滞后一轮）随 **`2.5.5-work.2`** 修好
       （commit `a3a004ea2`「fix: refresh loading animation provider on model switch」）。
       依据 **`任务书/任务书·F008 补充三·加载动画刷新时机修正.md`**（🔴🔴 优先级最高）。
       · **根因**：`ChatList.kt` 的 `currentProvider` **优先取历史消息的 `modelId`** → 那是「**上一轮已经回答过的**模型」。
         该动画渲染在 `if (loading)` 分支内，此时本轮回答尚未落库、没有 modelId → 只能从历史取 → 必然滞后一轮。
       · **正确口径（务必逐字照做）**：`assistant.chatModelId ?: settings.chatModelId`，
         **必须与真正发起生成处 `ChatService.kt:596-598` 一致**。
       · ⚠️ **这是 F008 主任务书 §5.4① 自己写错的口径**（原文写 `lastOrNull()?.currentMessage?.modelId ?: assistant?.chatModelId`），
         Codex 是忠实照做的 → **补充三只覆盖主任务书 §5.4①，其余三份不变**。
       · 🔴 **rebase/升级上游时必须保持这个口径**，不要被历史写法带回去。
  3. ✅ **已发布 `2.5.5-work.1`（versionCode 192，2026-09-29 16:49 北京）**，且已远程核验 APK 包内版本、包名与 F001~F008 全部功能标记。
- **已知待办**：
  - ✅ **发版收尾与重新发布 —— 已全部完成（2026-09-30 实测核验通过）**
    · 发布 **`2.5.5-work.2` / versionCode 193**；tag == master HEAD（`08fd0bdbe…`）—— **那个犯了两次的坑没再犯**
    · 旧的错 tag 也一起修了：`tag 2.5.5-work.1` → `1707fe2a0…`（= 192 / `2.5.5-work.1`）
    · 资产名正确（`RikkaHub.Work-*`）；`/releases/latest` → work.2（未勾 Pre-release）
    · `README.md` L3 = `RikkaHub Work`；`CHANGES.md` 资产名描述已更新，且有 `[v2.5.5-work.2]` 段
    · APK 核验：`package=me.rerere.rikkahub.plus` / `193` / `2.5.5-work.2`；`RabbitLoading`=0；R1 字段保留
    · ⏳ 唯一遗留（可选门面）：3 个旧 Release 标题 `Rikkahub Work 2.5.3-work.{1,2,3}` 仍小写 `h`
  - ✅ **F008 补充三（加载动画刷新时机修正）—— 已随 `2.5.5-work.2` 发布**（commit `a3a004ea2`）
  - ✅ **已完成（2026-10-03 至 2026-10-06）：合并上游 2.5.6 + F009 全部实施并推送**
    · **主文档**：`发布准备/上游合并指引·2.5.6.md`（三方比对实测：真冲突 **17** 个）
    · **配套**：`发布准备/给Codex的说明·2.5.6合并与F009.md`
    · **版本号**：**`2.5.6-work.1` / versionCode `194`**（🔴 只需 > 193；跟进 2.5.6 → N 归 1，
      ⚠️ 原计划的 `2.5.5-work.3` 已作废）
    · 🔴 **开工前先提交 F009 的本地改动**（`git checkout -b codex/f009-deepseek-web` 或 `git stash`）——
      F009 代码已写入本地但**未推送**，GitHub master 仍是 `08fd0bdbe…`（不含 F009）
    · 🔴 **F009 受 2.5.6 影响**：`ProviderSetting` 新增了 `customHeaders` 抽象成员 →
      新子类 `DeepSeekWeb` 必须同时实现 `customHeaders` 与 `loadingAnimation`
    · 🔴 **`Export.kt` 被上游改名**为 `ConversationExport.kt`（我们 F005 去水印要重新施加，搜 `rikka-ai.com`）
    · 🔴 **一个特例：`AssistantPage.kt` 故意不取上游** —— 上游 2.5.6 给它加了「复制记忆」UI（43 行），
      我们**保留 2.5.5 原版**（= 不显示该 UI）。理由：该功能将被 F010 取代，先不露头。
      ⚠️ **该文件从此与上游分叉**（已记入「上游升级需重做清单」）→ 详见合并指引 §4.4
    · 其余所有文件遵循「**能取上游就取上游**」
    · 参考：`发布准备/上游合并指引·2.5.4+2.5.5.md`（上一轮，存量参考）
  - 📋 **F009 DeepSeekWeb 内置供应商**（2026-09-30 立项，**已在动工**）
    · **任务书**：`任务书/任务书·F009 DeepSeekWeb内置供应商.md`（40K，自包含）
    · **设计文档**：`docs/11-设计-DeepSeekWeb内置供应商.md`（51K，13 项决策 D1~D13）
    · **视觉稿**：`预览/DeepSeekWeb-供应商界面预览.html`（37K，v2）
    · 🔴 **第 0 期验证**：`第0期验证-DeepSeekWeb可行性.md`（13K，**不随包分发**）
      → 三项：PoW 算对 / SSE 解析 / **全程 OkHttp 能否通**；**不通过就停**
    · **交付包**：`/workspace/Codex任务包-F009-20260930.zip`（3 文件 / 32.8K）
    · **抓仓库（3 个，含原插件）**：本 fork / `rikkahub/rikkahub` / **`cv-superding/dsh-deepseek-web-login`**
    · 量级 **C**（约 1500~2500 行，8 新建 + 约 20 修改）
  - ✅ **F010 记忆迁移多选已实施（2026-10-06）**：复制助手和切换记忆归属共用勾选式选择器；支持复制/移动、全选/反选、共享记忆移动警告；新助手记忆固定为私有
  - ✅ **DeepSeek Web 登录 UI 已修正（2026-10-06）**：登录区域纵向全宽排列，移动端 WebView 对话框适配，数字输入光标保持在末尾
  - 贡献说明临时文件（`CONTRIBUTING（不适用）md`）按维护者决定**不纳入仓库** → 该待办已关闭
  - 项目仅保留三种语言：`values`(en) / `values-zh` / `values-zh-rTW`；上游带来的 `values-ar`、`values-ja`、`values-ko-rKR`、`values-ru` 一律删除，新增文案只落这三份
  - 尚无自有 CI，APK 靠手工出包

---

## 六、文档来源（⚠️ 开发文档**不随本仓库分发**）

**本项目文档由维护者按需提供**，仓库内不保证存在。若你（AI 助手）发现缺少下列任一文档，**请向维护者索取最新版，不要凭猜测动手**。

⚠️ 尤其注意：**任务书会持续修订**（同一份可能已迭代十几版）。**务必确认拿到的是最新版**，旧版可能导致前功尽弃。

| 文档 | 用途 |
|---|---|
| 《RikkaHub 二次开发章程》 | **主文档，动手前必读** |
| 《任务书·F00x …》 | 各功能任务书（独立成篇、自包含、可直接交给 AI 执行） |
| 《任务书·F00x 补充…》 | **同号补充任务书，优先级高于主任务书**（主任务书可能被后续补充推翻）。⚠️ F008 有**三份**补充：`补充`（删兔子+删全局开关）、`补充二`（入口落点+匹配链）、**`补充三`（2026-09-30，加载动画刷新时机修正，最新）** |
| 《CHANGES》 | 用户可见变更记录（AGPL 合规）—— **权威副本在仓库根目录 `CHANGES.md`**，每次发版必须更新 |
| 《FEATURES》 | 功能台账（改动文件 / commit / 回滚）—— **仓库根目录有简版；完整版（含汇总表与「上游升级需重做清单」）由维护者另行提供** |
| 《00-摸底-代码地图与编译环境》 | 代码在哪、怎么编译、有哪些坑 |
| 《02-架构解析-代码结构与工程约定》 | **★★ 改代码前必读** |
| 《上游版本跟踪·\<版本\>》 | 上游发版后看这份：更新了什么、要跟进什么。**当前 = `docs/上游版本跟踪·2.5.5.md`**（覆盖 2.5.4 + 2.5.5）；**2.5.6 的跟踪 = 见 `发布准备/上游合并指引·2.5.6.md` §2** |
| 《上游合并指引·\<版本\>》 | **🔴 合并上游的可执行指引**（含命令与验收）。**当前 = `发布准备/上游合并指引·2.5.6.md`**；上一轮 `…·2.5.4+2.5.5.md` 与更早的 `…·2.5.4.md` 保留作历史参考 |
| 《版本号规则》 | 版本号权威规则 |
| 《F008-品牌加载动画预览.html》 | F008 的**视觉基准**（用浏览器打开；**不打包进 APK**） |

---

## 七、给 AI 助手的协作要求

1. **先读文档，再写代码**。写之前先确认"上游是怎么做的"，优先复用。
2. **执行任务书时逐条对照**，任务书里的"红线/验收"段是硬约束，不是建议。
3. **任务书与源码不符时**：以源码为准，但**必须明确告诉维护者哪里不符**，不要静默按源码改。
4. **不确定就停下来问**，不要猜。猜错在数据模型上是灾难性的（见 R1）。
5. **量级大的改动先做最小原型验证**再全量实现（例：F006 的 Compose 互操作，靠 Phase 0 原型才发现可行方案）。
6. **说"改好了"之前先确认真的重新编译装机了** —— 曾出现过"改了源码但没重出包"导致误判已修复的情况。

---

## 八、关键源码坐标速查

| 主题 | 路径（`app/src/main/java/me/rerere/rikkahub/` 或 `ai/src/main/java/me/rerere/ai/`） |
|---|---|
| 供应商设置模型（R1 重点） | `ai/.../ai/provider/ProviderSetting.kt` |
| 全局偏好（DataStore / 枚举 / R1 重点） | `app/.../data/datastore/PreferencesStore.kt` |
| 工具汇总与审批装配（F004） | `app/.../data/ai/tools/ChatToolFactory.kt` |
| `ask_user` HITL（R6） | `app/.../data/ai/tools/local/AskUserTool.kt` |
| 工具风险分级（F004） | `app/.../data/ai/tools/ToolRiskTiers.kt` |
| Chat Completions 请求装配（F007 / R5） | `ai/.../ai/provider/providers/openai/ChatCompletionsAPI.kt` |
| 更新检查（F003 / R4） | `app/.../utils/UpdateChecker.kt` |
| 聊天输入栏（F004 审批入口 / F006 玻璃） | `app/.../ui/components/ai/ChatInput.kt` |
| 加载动画（F008） | `app/.../ui/components/ui/LoadingAnimation.kt`（解析链 + 动画实现） |
| 加载动画的 provider 口径（F008 补充三） | 🔴 `app/.../ui/pages/chat/ChatList.kt` 的 `currentProvider` —— **必须 = `assistant.chatModelId ?: settings.chatModelId`**，与真正发起生成处 `app/.../service/ChatService.kt:596-598` 一致；❌ 不得用历史消息的 `modelId`（会导致「切模型后动画滞后一轮」） |
| 供应商配置组件（F008 入口落点） | `app/.../ui/pages/setting/components/ProviderConfigure.kt`（**3 个界面共用**） |
| 供应商内置清单 / `builtIn` | `app/.../data/datastore/DefaultProviders.kt` |
| 助手数据模型 | `app/.../data/model/Assistant.kt` |
| 品牌图标识别 / 本地图标 | `app/.../utils/AIIconMatcher.kt`、`app/src/main/assets/icons/` |
| 对话导出（F005 去水印） | 🔴 `app/.../ui/pages/chat/ConversationExport.kt`（**上游 2.5.6 从 `Export.kt` 改名而来**）—— 搜 `rikka-ai.com` 确认水印已删 |
| MCP 工具 schema（上游 2.5.6 重构） | `app/.../data/ai/mcp/McpToolSchema.kt`；`McpOAuthCoordinator.kt`（`localhost` 回调） |
| 图表工具（上游 2.5.6 新增） | `app/.../data/ai/tools/local/ChartDisplayTool.kt` + `app/.../ui/components/charts/` |
| 记忆读取范围（F002） | `app/.../data/repository/MemoryRepository.kt` 的 `scopeOf(assistant)`（写入侧在 `ChatToolFactory.kt`，读取侧在 `ChatService.kt`） |

<!-- ==== END rikkahub_work fork section ==== -->

## F012 第一期补充约定（2026-10-06）

- 基线为 `2.5.6-work.2 / 195`（`f79210c1`），开发目标为 `2.5.6-work.3 / 196`；本轮只生成 Debug，不构建 Release、不推送、不创建标签。
- Debug 仅编译和输出 `arm64-v8a`；不输出 x86_64 或 Universal Debug APK，正式版架构配置保持不变。
- APK、源码归档、校验值和交付说明统一放在仓库根目录 `artifacts/<versionName>/<批次>/`，不直接散放在下载目录。不同批次分目录保留，`artifacts/` 不提交 Git、不纳入源码压缩包。
- 只实施模式切换、组员/群组管理、群组配置和占位聊天页，不接群聊生成、消息归属、存储或记忆机制。
- 新页面复用 `AssistantPage` / `AssistantDetailPage` 骨架与标准组件，颜色使用 `CustomColors` 和 `MaterialTheme.colorScheme`。
- `Settings` 仅追加带默认值的 `uiMode`、`groupMembers`、`groups`，同步 DataStore 读写与无效标签/组员引用清理；不迁移 Room。
- 从助手导入组员是名称/模型/提示词/流式/思考预算的独立快照，不存助手引用。
- 不修改 `Conversation`、`UIMessage`、工具契约、F003/F004/F007/F008/F009 的既有逻辑；群组路径与原聊天路径隔离。
- 只使用英文、简体中文、繁体中文；不添加依赖、硬编码颜色或离屏混合模式。

## F012 修正单②至⑦补充约定（2026-10-07）

- 当前仍为 `2.5.6-work.3 / 196`，以本地未提交工作区为准；仅 ARM64 Debug、完整源码，不构建 Release、不执行 commit/tag/push、不操作设备。
- 原一期中“按创建时间排序”和“只读输入栏”的范围被②至⑦取代：库列表顺序可拖拽并保留，群内 priority 独立；使用真实 ChatInput 但发送只提示并清空，独立 GroupVM 草稿，不接群聊生成。
- Group 的资源设置归属群组、数值参数归属 GroupMember，所有新增字段带默认值；助手快照仍只复制原五项，不复制数值调参。
- 群聊记忆范围必须为 `grp:`，不可与 F010 的 `g:` 或助手范围混用；本期仅在群组设置页管理，生成读取后续接入。
- 复用 MCP/本地工具的临时 Assistant 只当组件参数，绝不能写入 settings.assistants。
- 群组背景用独立 GroupBackground，保留 hazeSource 和同一 LiquidGlassChatHost/熔断路径，不改 AssistantBackground。
- 唯二共享组件例外：AssistantLocalToolContent private -> internal；BackgroundPicker 添加默认 label/description。其余 ChatInput/玻璃宿主/Background/MeshGradient/McpPicker/ExtensionContent/PropertyEditor/CardGroup/ReorderableDrag 不改。
- 群组输入栏展示/调整当前聊天助手模型等是一期已知取舍，必须在 CHANGES 和交付说明记录；实际群聊生成与资源接线仍留第二期。
- 上传文档 AGENTS 中的旧发布状态与阿拉伯语保留描述不覆盖当前工作区约定；本项目始终只保留 values、values-zh、values-zh-rTW。

## F012 修正单⑩补充约定（2026-10-07，优先于上述旧口径）

- 以维护者更正的“思考预算改为群组级并由输入框调节”任务书为准，作废“下移”说法；仍为 `2.5.6-work.3 / 196`，仅 ARM64 Debug 与完整源码，不构建 Release、不提交/推送/打标签、不操作设备。
- 思考等级归属 Group，追加带 AUTO 默认值的 reasoningLevel，复用现有输入框灯泡读写当前群组；不得新增 UI、移动按钮或修改 ReasoningButton/ReasoningPicker。群组模式无条件显示，聊天模式保持原模型能力守卫与助手读写。
- 允许第三处共享组件例外：ChatInput 追加默认 null 的 reasoningLevelOverride / onUpdateReasoningLevelOverride，并仅覆盖灯泡读写。上游升级需同时重套④的 AssistantLocalToolContent 可见性、⑦的 BackgroundPicker 默认文案参数与⑩的 ChatInput 覆盖接口/ChatPage 接线；取代旧“唯二例外/ChatInput 不得改”口径。
- GroupMember 的旧 reasoningLevel 和 importSnapshot 逻辑完全保留，仅加注释；从助手导入的当前有效行为特征只剩 streamOutput，旧思考值保留兼容但不生效，不自动带入 Group。
- 从已知取舍中移除思考等级；模型、工具审批、快捷消息仍沿用当前聊天助手配置，本单不处理。无群组调节时复用创建提示，不修改助手；群聊请求/生成接线留第二期。
- 保留②至⑦的输入栏/独立草稿/玻璃路径、⑧透明顶栏及⑨胶囊同底色；不新增依赖或资源 key，不改 GenerationLoop/ChatService/Room，仍只保留三语。无设备授权时不能以编译或静态核对替代实机截图/录屏验收。

## F012 修正单⑪至⑬补充约定（2026-10-07，优先于上述旧口径）

- 仍为 `2.5.6-work.3 / 196`，仅 ARM64 Debug 与完整源码，不构建 Release、不提交/推送/打标签、不操作设备。**⑧⑨⑩ 已完成并核对通过，本轮只做⑪⑫⑬**，不得回退任何一项。
- **⑪ 群聊列表对齐聊天记录**：抽屉 `GroupChatList` 改为「日期分组头 + 置顶分组头 + 单行胶囊（`RoundedCornerShape(50f)`、`padding(horizontal = 12.dp, vertical = 6.dp)`）+ 长按菜单（置顶/取消置顶、重命名、编辑群组、删除）」，`Group` 追加 `isPinned: Boolean = false`，日期用 `createdAt`。
  🔴 **抽屉排序（`isPinned` 降序 → `createdAt` 降序）只用于渲染，绝不写回 `settings.groups`**；拖拽排序仍归群组设置页 `GroupPage` 独有，抽屉内不提供拖拽。
  分组头**复用而非复制**：`ConversationList.kt` 的 `DateHeaderItem`（:178）、`PinnedHeader`（:199）由 `private` 提为 `internal`，`PinnedHeader` 追加带默认值的 `label` 参数（原调用点零改动）。`ConversationItem` / `ConversationList` / `ConversationListItem` 一律不改。
- **⑫ 群聊顶栏按钮组**：`GroupChatContent.kt` 的 `actions` 改为「`设置(Settings03)` + `新建(MessageAdd01)` + `⋮(MoreVertical)`」，`⋮` 内为「`记忆(Brain02)` → `Screen.GroupMemory` **二级页面**」与「`会话列表(LeftToRightListBullet)` → 占位提示」。仅新增 `group_new_chat` / `group_chat_options` 两个 key；复用 `assistant_page_tab_memory`、`more_options`、`group_next_phase`，**值不得修改**。群组设置页既有记忆入口保留。群为 `null` 时点记忆不得崩溃（须 `group?.let`）。
- **⑬ 修正⑩的两个实机缺陷**（维护者实测）：
  ① `ChatPage.kt` 的 `group?.reasoningLevel ?: ReasoningLevel.AUTO` 回退，导致无群时灯泡仍显示、且值恒回弹「自动」→ 去掉回退值，无群时 `override` 为 `null`；
  ② `ChatInput.kt` 的 `ModelSelectorButton` 在群组模式无条件渲染且读写当前助手模型 → 改为 `if (!groupMode)` 不渲染。
  为此 `ChatInput` 追加 `groupMode: Boolean = false`；`showReasoningButton` **分模式**：`groupMode` 为 `true` 时只看 `reasoningLevelOverride != null`（**完全不再看 model**），`false` 时保持原 `model?.abilities?.contains(ModelAbility.REASONING) == true`。
  搜索、工具审批、快捷消息本轮不动，仍属⑤的已知取舍。
- 🔴 **上游升级需重做清单更新为四处**（**取代旧「唯二例外 / ChatInput 不得改 / 第三处例外」口径**）：
  ① `AssistantLocalToolPage.kt:76` 的 `AssistantLocalToolContent` `private` → `internal`（④）
  ② `BackgroundPicker.kt` 的 `label` / `description` 默认参数（⑦）
  ③ `ChatInput.kt` 的 `reasoningLevelOverride` / `onUpdateReasoningLevelOverride`（⑩）**+ `groupMode`（⑬）+ 灯泡显示条件分模式、模型选择器 `if (!groupMode)` 分支（⑩⑬）**
  ④ `ConversationList.kt:178/199` 的 `DateHeaderItem`、`PinnedHeader` `private` → `internal`（⑪）
  另 `ChatPage.kt` 被⑩与⑬共同修改（`ChatInput(...)` 调用块），属同一范围的需重做项。
- 保留③至⑩的既有成果：独立 `GroupVM` 草稿、输入栏动画与液态玻璃路径、⑧透明顶栏、⑨胶囊同底色、⑩的 `Group.reasoningLevel` 与 `GroupMember.reasoningLevel` 兼容保留。**不回退任何一项。**
- 语言仍只保留 `values` / `values-zh` / `values-zh-rTW`；不新增依赖、不改 `GenerationLoop`/`ChatService`/`Room`/`Settings` 既有字段；群聊生成与记忆读取接线仍留第二期。

## F012 二期 A 当前约定（2026-10-09，优先于上述一期状态）

- 当前开发版 `2.5.6-work.3 / 196`，上游基线 2.5.6；HEAD 为 `f79210c1`，一期修正①至⑬及二期 A 仍未提交。只交付 ARM64 Debug 与完整源码，不构建 Release、不 commit/tag/push、不操作模拟器/设备、不使用真实账号/API 验证。
- 群聊已接入生成与消息持久化，旧段落里的“占位/第二期未接入”是一期历史。只做二期 A：按 enabled 和 priority 严格串行，成员可见前面的发言；不使用 talkativeness/标签策略，不做子群、权重、引用、主动发言、独立状态机或新审批配置。
- 固定占位助手 UUID 为 `8d78b652-5242-4f1b-9c03-a7712328b5c4`，绝不能 random；临时 Assistant 仅作为请求参数，不能写入 settings.assistants。Group 新字段 enableMemory=true、systemPrompt=""、conversationIds=[] 必须保留默认值及序列化。
- 记忆是会话级 `grp:<groupId>:<conversationId>`；旧一参 `grp:<groupId>` 保留，并事务迁移到首个会话，保留 ID。记忆入口在当前会话顶栏，不在群组设置页；工具写入检查 scope，不得修改其他桶。
- 群聊进全库备份，但不进普通列表/置顶/标题或全文搜索/FTS/统计。FTS 采用任务书方案乙，在索引入口跳过，搜索再过滤旧项；统计扩展函数加可选排除参数，不改 Room schema 或旧 DAO 签名。删除群须停止生成并清理关联会话和记忆，复制群不复制 conversationIds。
- GroupSender 保存 memberId/memberName；头像来自组员库，成员已删除时回退头像但保留历史名。请求前缀只通过 GroupSpeakerTransformer 添加，正文/工具参数不改。生成、队列、前台通知、Partial 审批和 ask_user 均复用原设施，GenerationLoop 未修改。
- 上游升级需重套的一期四处组件例外仍有效；二期共享改动的实际名单见 FEATURES 的二期 A 章节，已超过原估算 11 处，不以数字掩盖修改范围。尤其保留 MCP 可选 Assistant 参数、群统计排除、GroupSender 引用分类，以及 ChatInput 群模式隔离；单聊默认参数与行为不变。
- 保留⑧透明顶栏、⑨胶囊同底色、⑩群级思考、⑪列表、⑫顶栏三按钮、⑬隐藏群模型选择。输入栏现隐藏属于单聊的搜索/审批/快捷消息入口，避免误改助手；群聊语音和压缩尚未实现。
- 只保留英文/简中/繁中，不新增依赖、硬编码颜色或离屏混合。台账与交付说明区分自动检查和设备验收，后者未经执行不得标通过。

## F012 二期 B/C/D 当前约定（2026-10-10，优先于上述二期 A 范围）

- 依据维护者授权的 `Codex任务包-F012二期BCD-20261010.zip`，仍保持 `2.5.6-work.3 / 196`，仅 ARM64 Debug 和完整工作区源码；不构建 Release、不 commit/tag/push、不操作设备或真实账号/API。
- 维护者最新指示为“BCD 改完再生成 APK 和源码”，覆盖任务包的中途出包建议。完成 B/C/D 的全部实现和自动检查后，统一交付一批产物，不中途等待设备检查；设备验收由维护者执行，未经实测不能标通过。
- `Group.toolApprovalMode` 默认 Partial、非 Transient；toAssistant 传入群级档位，ChatInput/ChatPage 复用群级思考覆盖参数模式。无群隐藏审批按钮，群模式回调缺失不得退回修改聊天助手。既有 ToolApprovalButton、风险分级、Partial 的 OR 升级与 ask_user 恒确认不变。
- B 完整复制重新生成群/会话/MessageNode 的 ID，保留 UIMessage ID、分支选择、会话标题及时间，物理复制所有分支附件（含工具结果嵌套附件）、本地背景和会话/遗留群记忆。失败清理新群记录、会话、记忆及复制文件，不改源群。copyWithForkedFileUrl 仅 private → internal，函数体不变；它实际是 ChatService 的成员扩展，通过 with(chatService) 调用，不是任务书所写的顶层函数。复用既有 copyMemories，不暴露 DAO；GroupVM 注入 Context，不改基类。
- C 的 groupTags 从空开始，旧群组/组员标签需要重新选择，组员库显示可关闭提示；assistantTags 及聊天助手不变。新建/编辑组员标签必填、群标签非必填。副群主在已启用成员中最后总结一次，用户 @ 仅限定已启用的本群成员；全部提及均无效时回退普通顺序。不引入内部消息、副群主 @ 调度、权重、并行或新状态机。
- D 以滑动引用补充为准：组员气泡向左、用户气泡向右；引用态用按模式/群/会话键控的 remember，非 rememberSaveable。长按组员头像和输入 @ 共用 insertMention，光标在插入文本后。UIAvatar 追加默认 null 的 onLongClick，仅群头像启用同层长按，普通头像保持原 Surface 点击路径，避免任务书外层长按被内部点击吞掉。
- GroupQuote 随消息持久化，在既有内存队列中保留（不新增队列持久化）。可引用清单为当前历史最近十条有正文的用户/组员消息，单成员审批恢复保持同一清单；解析首个现有 Text 的合法标记，只认清单内 ID。无合法 ID 保留原文、不挂伪引用，有合法 ID 则清理识别到的标记并只挂首个合法目标。请求侧引用和说话人前缀合并到首个现有 Text，绝不新增/重排 parts，保留 A 修正二的 reasoning 顺序及自身前缀剥离。ask_user 显示提问组员，不改既有 HITL/审批设施。
- 上游升级除 A/一期例外，还需重套 ChatInput/ChatPage 群审批、引用及补全接线，PreferencesStore 的 groupTags 读写，UIMessageAnnotation 的 GroupQuote，MessageQueue 默认 annotations，ChatInputState/ChatCompletionProvider 提及接口，ChatMessage/ChatMessageTools/UIAvatar 的群模式 UI 分支；具体文件及回滚边界见 FEATURES。
- 只保留 values / values-zh / values-zh-rTW，保留一期修正①至⑬、二期 A 及两份修正成果。上传 AGENTS 的旧版本状态、阿拉伯语描述不能覆盖本地约定；本段合并新增规则，不整文件替换已有 AGENTS。

## F012 BCD 修正 / C+1 / E 当前约定（2026-10-12，优先于上述旧范围）

- 当前仍为 `2.5.6-work.3 / 196`，仅 ARM64 Debug 与完整工作区源码，目录 `artifacts/2.5.6-work.3/F012-BCD-C1-E-debug/`。维护者已授权实施整个新包，统一完成再交付；不 Release/commit/tag/push，不操作设备/模拟器或真实账号/API，不覆盖旧批次。
- 抽屉群选择器与当前群会话列表分工；会话重命名/置顶只改对应列，严禁拿缺 messageNodes 的轻量列表对象 updateConversation。默认新对话自动编号，删除只针对选中群会话；顶栏重复会话弹窗移除。
- C+1 enableDeputyDispatch 默认 false。开时先分派，有效点名按 talkativeness 降序，其他组员保留 priority，最后副群主总结；无有效点名不追加总结，不重复普通成员。用户 @筛选保留；关闭时副群主仍最后普通发言一次。复用 extractMentions，成员名优先标签名，忽略禁用/非本群/自己，dispatch 只一次、SUMMARY 不再解析 @。
- GroupTurn 区分分派/发言/总结，quote 缓存按 turn 下标；审批保留 round 当前 index，重建恢复用 indexOfLast 并参考本轮已保存分派正文，不增加内部消息/role/annotation。任务书追加重复成员的示例由验收顺序覆盖。
- Responses API 保留；DeepSeek capability 禁加密请求、回传已有 reasoning_text，旧加密元数据不阻止明文；OpenAI 加密行为和 F007 原 ChatCompletionsAPI 不改。只密文无明文的真实响应未经联网验证，不宣称已解决服务端所有情形。
- 群压缩只开独立入口，不放开 allowConversationActions。summaryAsText 不改，另加说话人格式化；摘要仍 UIMessage.user，近期 message ID/注解保留。分层默认开：群主/副群主详细、其他成员按名简要并保头尾；独立 groupCompressPrompt 使用现有 {key}，完整 DataStore 读写与默认值兼容。
- 自动压缩提醒默认 true，仅群模式；整轮成功完成且 session 无任务/待审批工具后检查 token 或消息阈值。到阈值先弹窗，确认才调模型，暂不后 20% 迟滞。进度显示与判断共用 ContextUsage，无机器人图标；聊天模式消息计数/压缩行为不变。手动框阈值30%～95%，拖完立即保存，聊天模式隐藏。
- Model 无独立 contextLength 字段：群上限>0 时使用，否则128,000；输入用量先 promptTokens+cachedTokens，无有效真实用量时启发式。压缩后的旧保留消息 usage 失效，通过消息时间边界回退估算。不可把估算当真实完整请求 token，也不改 Room schema。
- 群压缩先加载 getConversationById 完整节点并校验当前会话快照，预留原 session job 防并发保存；任务失败不写摘要。所有新序列化字段均有默认值，三语、旧组件例外和一期/A/B/C/D成果必须保留。自动检查不替代维护者的设备/覆盖安装/供应商验收。

## DeepSeek 修正 / F012 F 当前约定（2026-10-13，优先于上述旧范围）

- 维护者已授权整个 `Codex任务包-20261012-DeepSeek修正与F012F.zip`，并要求“一次性交付”：DeepSeek 修正、F-1、F-2 全部完成后统一交付，覆盖包内分阶段出包要求。保持 `2.5.6-work.3 / 196`、ARM64 Debug、完整工作区源码；目录 `artifacts/2.5.6-work.3/F012-DeepSeek-F-debug/`。不 Release/commit/tag/push，不操作设备或真实账号/API，不覆盖前批。
- DeepSeek 修复只落共享 ChatCompletionsAPI/ResponseAPI。host/model 方言+含工具+思考开启时，续答空/缺 reasoning 也必须回传；显式 `thinking.type` 覆盖能力/等级默认。不对其他厂商、无工具、关闭思考强制补空；保留 F007、OpenAI 密文路径、群前缀 mapIndexed 的原 parts 顺序，不加群模式判定。
- Group 新默认 workspaceId=null、enableRecentChatsReference=true、enableWebSearch=true、enableTimeReminder=false、timeReminderIntervalMinutes=60 全部持久化；toAssistant 传完整群资源配置，两个会话级覆盖开关明确 false。Assistant 属性反射测试必须随上游新增字段更新。群工具不新增白名单，沿原 createTools；审批、ask_user 恒确认及 F009 网页只读限制不变。
- createTools 默认 conversationScopeAssistantId=assistant.id，群显式 null 查询全部单聊；SQL 先排除群占位助手再 LIMIT，既有 FTS 群过滤不回退。群工具和 GenerationLoop 都传会话 cwd；附件菜单绑定/目录和文件补全使用群 workspace，不动单聊助手。群 CWD 只更新对应数据库列，不用轻量会话覆盖消息；切换工作区清理群内会话 CWD。
- WorkspaceEntity owner/shared_rootfs_from 默认 NULL，Room25→26 自动加列且导出26.json；F-2 不再改 schema。旧 owner=null 两边可见，聊天/群组新建分别 chat/group，管理页默认null。删除同步清理助手/群绑定；normalizeGroupData 纯函数，未传有效工作区集合时保留绑定，启动显式传 ID 集清洗。
- WorkspaceManager 上游模块仅加 rootfsOverride 默认null 与 linuxDir 一行，null行为不变。Registry 只拿baseDir不反向注入manager，按 source.id 找 source.root，拒绝失效/自引用/链式/非法路径；每次实际访问前刷新。复用READY独立source，不下载rootfs、不复制环境，文件和PRoot临时目录独立；Python/pip、/tmp、/var/tmp共用，明确展示、不擅自增加/tmp挂载。
- 共享工作区隐藏安装入口且 repository require 拒绝；删群只删自身物理root，绝不沿linuxDir删源。删源事务清空依赖 sharedRootfsFrom、标BROKEN、保留私有文件；不静默创建替代环境。创建/安装/删除及文件/命令操作锁住生命周期，查询/流保持可响应。内置终端也通过manager解析，源失效/重装时关闭相关session；SAF只创建files。启动清理须先刷新registry。
- 新字段/default/schema不能为回滚而删除。未提交时逐文件对照前批源码反向应用当前功能，保留一期/A/B/C/D/C+1/E；schema26数据降级不保证。上游重套清单及已验证/设备待验边界记 FEATURES 与本批 DELIVERY，不能将设备测试编译或本机shell夹具写成Android/供应商实测。

## F012 F-1 归属入口与共享环境补充（2026-10-13，覆盖上述共享限群设计）

- 依据新版“工作区归属入口与文案(1)”补充，仍为 `2.5.6-work.3 / 196`。仅交付 ARM64 Debug 与完整源码，目录 `artifacts/2.5.6-work.3/F012-workspace-owner-debug/`，保留所有前批成果，不 Release/commit/tag/push，不操作设备或真实账号/API。
- 管理页卡片菜单在重命名和删除之间新增设置归属。setOwner 仅更新 owner/updatedAt，不清理群或助手绑定；已绑定且改归属时显示说明。null 的过滤逻辑仍是两边可见，持久化字段与 Room26/schema 不改。
- 管理页新建增加默认未归属的归属选择，以及环境选择。管理页、助手页、聊天/群组 sheet 均默认预选首个 READY 独立源；手动选独立或其他源后不得被列表更新覆盖。无源默认独立。放宽共享限制只删除 require(owner == "group")，保留源存在、非共享、路径与 READY/rootfs 检查。
- 共享实例整张“启用 Shell”卡隐藏；来源/代价移到“工作区信息”的“共用环境”。非共享保留安装/重装/进度及原文案；数据层禁止共享实例独立安装继续有效。
- 新建/归属保存失败保留对话框并展示错误，防重复提交；复用 Select/AlertDialog，不新增依赖。三语“未归属”去括号，新增归属标题、入口、绑定说明与共享信息标题。
- 上游共享需重套：WorkspacePage.kt、WorkspaceVM.kt、WorkspaceDetailPage.kt、WorkspaceRepository.kt；fork 自有 WorkspaceCreateButton.kt 也保留默认源/手动选择保护，三语资源同步。回滚逐文件反向应用本批，保留旧 F012 和 Room26，不整文件 checkout。

## F012 F-1 补充二 当前约定（2026-10-13，群组专属修订版，优先于上述旧范围）

- 以“RikkaHub Work-F-1补充二修订（群组专属）-20261013.zip”的第2版为准，覆盖旧补充一及补充二的全模式安装迁移和共享放宽方案。版本保持 `2.5.6-work.3 / 196`；仅 ARM64 Debug 与完整工作区源码，目录 `artifacts/2.5.6-work.3/F012-workspace-group-only-debug/`，不覆盖前批，不 Release/commit/tag/push，不操作设备或真实账号/API。
- WorkspaceOwnerScope.includes() 保持 `owner == null || owner == value` 原样，未归属仍两边可见。Screen.Workspaces 为 data class、scope 默认 null，FilesPicker 按 groupMode 传 chat/group，GroupConfigPage 传 group，ExtensionsPage 不传；页面过滤但 VM 仍给全量 flow。新建默认归属=scope，全部视图默认 null；名称重复检查、环境来源及来源名称继续使用全量列表。
- 安装入口只对 owner=group 搬迁：详情页整卡不渲染，管理页菜单仅 owner=group 且 sharedRootfsFrom=null 显示安装/重装，顺序重命名→设置归属→安装→删除。聊天/未归属继续详情页安装，WorkspaceDetailVM 原安装状态/方法、进度、对话框与失败弹窗保留。WorkspaceVM 承接群列表的 workspaceId+progress/error，预留单槽防并发、先关对应终端、取消异常重抛、finally 清进度；列表安装期间全部安装项置灰。
- RootfsProgress、InstallRootfsDialog、DEFAULT_ROOTFS_URL 原样搬到 WorkspaceInstall.kt，仅提升 internal，详情和列表共用一份。共用环境信息在详情信息卡；settingsError、兼容模式、审批、文件页、顶栏及下载文案/URL 保持。已有非群共享记录不删除、不重置环境，仍禁止独立安装。
- 共享创建恢复 `require(owner == "group") { "Only group workspaces can share rootfs" }`，只加回这一行，来源存在/非共享/合法路径/READY 校验和 createGroupWorkspaceFor 不改。WorkspaceCreateButton 仅 GROUP 显示/预选复用源；管理页仅归属=群组显示/预选。切回 chat/null 清空源，提交也明确传 null；手动选择后列表更新不覆盖。setOwner 仍只改归属/时间，不解绑、不清共享列；历史共享记录继续读取兼容。
- 不改 WorkspaceOwnerScope、Registry/Manager、owner 类型/default、Room26/schema、版本、DeepSeek/工具审批或三语现有值。本批无新依赖/语言/key；shared_environment 已在前批提供，不重复新增。
- 上游重套本轮 RouteActivity、FilesPicker、GroupConfigPage、ExtensionsPage、WorkspacePage、WorkspaceVM、WorkspaceDetailPage、WorkspaceCreateButton、WorkspaceRepository 的增量，并带新 WorkspaceInstall 与路由/共享测试；WorkspaceDetailVM 与前批完全等价保留。前批 WorkspaceOwnerScope、WorkspaceSelectSheet、AssistantBasicPage 补丁仍保留。对照前批源码逐项反向回滚，不整文件 checkout/reset，不删除持久化字段；自动检查和手机验收分开记录。

## F012 二期-F 回退单 当前约定（2026-10-13，优先于上述所有旧范围）

- 本轮以“RikkaHub Work-回退共用Rootfs与安装入口-20261013.zip”为准。保持 `2.5.6-work.3 / 196`、ARM64 Debug、完整工作区源码；目录 `artifacts/2.5.6-work.3/F012-workspace-rootfs-rollback-debug/`，不覆盖前批。不 Release/commit/tag/push，不操作设备或真实账号/API。
- 共用 Rootfs UI 与机制全部移除：删除 WorkspaceRootfsRegistry、rootfsOverride、注入、共享创建/校验/DAO/终端分支，删除复用选择器、来源说明及三语六个 key。新建均为独立、未安装工作区。删除 WorkspaceSharingTest/SharedRootfsTest，使用 WorkspaceBasicTest 保证基础行为。
- 数据库字段及列保留，WorkspaceEntity 和 Room26/schema 不变。checkIntegrity 开头把历史 sharedRootfsFrom 非 null 的记录清为 null、shellStatus=DISABLED，再读全表做原完整性检查；保留归属、绑定、私有文件和原源环境，需要用户自行重新安装。清理按记录只执行一次，不删除文件。
- 安装统一恢复到详情页：三个组件原样搬回 private 后删除 WorkspaceInstall.kt；所有归属均显示“启用 Shell”。列表移除安装项/进度/对话框与 VM 安装状态。WorkspaceDetailVM 完全不动，settingsError、兼容模式、工具审批、文件页及顶栏保留。
- 保留 WorkspaceOwnerScope.includes()、Screen.Workspaces(scope) 与三个导航点、按来源过滤、设置归属、新建归属及“未归属”去括号。WorkspaceSelectSheet 每行显示“Shell 状态 · 归属”，只复用已有 owner key；绑定不改变归属。
- 源码核实偏差：GroupStorageTest 仍调用删除后的 deleteAndDetachDependents，无法原样保留并编译；只将这一项更新为删除选中工作区不影响其他记录，其余群存储测试和 WorkspaceMigrationTest 不动。生产 sharedRootfsFrom 引用仅保留实体字段及启动清理。
- CHANGES 必须显著记录移除“复用已有 Linux 环境（共用 Rootfs）”；FEATURES 记录文件清单/回退边界。DeepSeek、F009 只读、F004 审批、F012 其他阶段、F006/F008 不改；只保留三语，不新增字符串或依赖。
- 上游重套清单：RouteActivity、WorkspacePage、WorkspaceVM、WorkspaceDetailPage、WorkspaceSelectSheet、FilesPicker、GroupConfigPage、ExtensionsPage、WorkspaceCreateButton、WorkspaceRepository、WorkspaceDAO、WorkspaceTerminalSessionManager、RepositoryModule、workspace/WorkspaceManager。逐项对照前批源码反向应用，不整文件 checkout/reset；已清理的数据不会通过代码回退自动恢复。

## F012 群内昵称与群内头像 当前约定（2026-10-13，与回退单同批交付）

- 本轮还包含“RikkaHub Work-群内昵称与头像-20261013.zip”，与上一回退单一起生成 `2.5.6-work.3 / 196` ARM64 Debug 和完整源码，交付目录沿用 `F012-workspace-rootfs-rollback-debug/`。不 Release/commit/tag/push、不操作设备或真实账号/API。
- GroupMemberRef 仅追加带默认值的 nickname=""、avatar=null；withOrderedMembers trim 昵称，其他字段及默认值不变。GroupMember、GroupVM、PreferencesStore、数据库及 Room26/schema 完全不动。
- GroupChat 的 memberRefOf(Uuid/String)、displayNameOf/displayAvatarOf 解析群内覆盖；CompositionLocal 只承载显示，按当前渲染 mode 提供 group/null。历史气泡不改注解或数据库，实时读取昵称/头像；清空昵称回落当前本名，成员/群引用失效时保留历史名及默认头像。工具提问卡、长按 @、成员列表和输入 @ 候选同步。
- task 源码偏差：chatContent 实为单聊专用，提供点放到 AnimatedContent 的共同 body；withGroupSender 会优先 member.name，因此调用前用临时 member.copy(name=群内名)，函数体/签名不改；resolveDispatch 实际只有一个 extractMentions 调用，连同 speakingMembers 均传别名。生成 framePrompt/通知与 toAssistant 使用群内名，原前缀及 parts 顺序完全不改。
- 编辑头像立即提交并保留昵称草稿，昵称仅保存时 trim 并提交；保存带最新头像避免异步写回旧值，不额外添加头像清除入口。已有 UIAvatar 选择器与保存/移除按钮复用，旧 group_next_phase 保留。
- 三语各新增仅 group_nickname_hint/group_avatar_hint；不建其他语言。GroupMemberProfileTest 检查旧 JSON、群间隔离、清空回落、消息昵称/parts 保留、别名点名与调度、复制/排序/归一化保留。实际点击/截图/覆盖安装仍由维护者验收。
- 上游重套申报：ChatMessage.kt、ChatPage.kt、ChatService.kt；fork 文件 Group.kt、GroupChat.kt、GroupConfigPage.kt、GroupConfigDialogs.kt 和新 GroupChatContext.kt 随源码保留。CHANGES/FEATURES 与交付逐项验收说明同批同步。
- 本批验证：121套件/818项Debug JVM测试全绿，ARM64 Debug及androidTest代码编译通过；新增profile7项、独立工作区6项。仅安装取消夹具使用127.0.0.1，不用外部服务/真实账号。相对前批24改/3增/4删，其他源码哈希一致；版本/包名/ARM64-only/前批Debug签名/WASM均通过。设备交互、覆盖安装与真实PRoot/供应商仍待维护者验收，最终Lint报告随交付。
- 最终Lint为44既有错误/249警告/3提示：错误与前批完全一致，无新增错误；仅group_next_phase按任务书保留变为未使用警告。没有baseline或suppress。完整源码1887文件含子模块385文件，ZIP哈希/CRC/gradlew执行位通过；产物与说明在本批artifacts目录，前批保留。

## 2.5.6-work.3 Release 本地交付（2026-10-14，覆盖历史 Debug-only 打包范围）

> 以下记录本轮最初仅打包的授权与结果；维护者随后已发布APK并授权源码同步，当前范围以末尾“正式发布与源码同步”段为准。

- 维护者明确要求只生成三个 Release 包和完整 GitHub 更新日志，暂不上传源码。允许使用已配置的本地 Release 签名；不生成 Debug、不 commit/tag/push、不建 Release、不操作设备或真实供应商。
- 版本固定 2.5.6-work.3 / 196，Release 包名 me.rerere.rikkahub.plus；沿用已发布 work.2 的 Release 证书。保留 Debug 包名和配置，不拿 Debug 证书给正式版签名。版本无需再次递增；发布成功后下一正式版 versionCode 至少197。
- 三包命名 RikkaHub.Work.2.5.6-work.3-{arm64-v8a,universal,x86_64}-release.apk，目录 artifacts/2.5.6-work.3/F012-release-20261014/。构建用 :app:assembleRelease，不用 buildAll 或 assembleDebug。
- 功能源码与最终回退/群内身份 Debug 批次1887文件核对相同，本次只改发布台账及说明；完整更新日志按work.2到本版最终行为整理，不把历史共享Rootfs或占位功能写成当前能力。
- DeepSeek 双协议推理回传修正已在源码，须如实说明；进一步挂起的排查不新增实现，不声称所有端点问题已实测解决。未经设备/账号验证不得删除待验状态，不把本地出包标为已发布。
- 最终签名、包名/版本、三个ABI、非debuggable、三语、WASM、测试和哈希核验随本批交付，发布日志不使用“见某文件”替代具体改动。上传/标签/远程状态留待维护者另行授权。
- 本轮 `:app:assembleRelease` 成功（11分54秒），Release Lint Vital通过；三个APK已核验196/work.3、包名、各语言应用名、ABI、三语、WASM、ZIP CRC、非debuggable及与work.2一致的V2签名。原Debug APK哈希/时间不变，未新建源码ZIP。
- 工程未注册 `testReleaseUnitTest`；只运行 `testDebugUnitTest`，不打Debug包。功能代码未变，Gradle复用121套件/818项全绿报告（44秒任务检查、全部UP-TO-DATE）；不称为新执行818项或Release变体测试。全仓Lint44既有错误/249警告/3提示仍保留，设备、覆盖安装和真实供应商验收未执行。

## 2.5.6-work.3 正式发布与源码同步（2026-10-14，覆盖历史禁止推送范围）

- 维护者已明确授权补齐发布/F006压测文档、提交完整源码、推送origin/master及将远端2.5.6-work.3标签重指向本次源码提交。保留远端README，不上传开发文档、凭据、keystore、缓存或artifacts，不重复上传APK，不启动F013。
- 版本仍为2.5.6-work.3/196，已公开Release的三个APK哈希与本地一致；错误旧tag指向fedf4d44（195/work.2），纠正时用明确旧值的force-with-lease，只更新该标签。master只允许快进推送，最终tag须与master源码HEAD一致。
- 提交前运行全模块JVM测试；功能代码及Room26 schema须与Release构建基准一致，允许台账及远端README变化。F006实机结论仅同步维护者反馈，不替其他功能填写手机验收通过。下一正式版versionCode至少197。

## F013 / F014 当前约定（2026-10-15，覆盖旧打包范围）

- 维护者要求 `2.5.6-work.4 / 197`，仅 ARM64、x86_64、Universal 三个签名 Release 与完整源码，不生成 Debug、不 commit/tag/push、不操作设备/真实账号。产物放 artifacts/2.5.6-work.4/ 的独立批次目录。
- F013 主任务书与补充一执行；补充二及维护者澄清优先：browser_open=L3_REWRITE，只有它可拉起页面，其他未打开返 NO_BROWSER。助手工具开关追加第九项，GroupLocalToolPage 传 showBrowser=false，ChatService 群轮次排除 browser_ 前缀，不改 Group 数据模型。
- 仅八个固定浏览器工具，无任意 JS/cookie/raw DOM/截图/无头；过滤必须在离开进程前，包括手动投喂、标题/URL/操作标签。密码/隐藏/脚本/表单值不提取，高危 JS+Kotlin 硬拒，无放行开关。只一个可见 WebView、按来源对话隔离，切模式同实例 reload，不清存储。启发式限制诚实提示。
- F014 数据层零改动，复用原 F010 picker/migrateMemories，默认 COPY，空选择不迁移。群目标用两参 scopeOfChatGroup，来源按 scope 去重，一次 DAO.getAllMemories 统计；不改原 picker/selector/VM/DAO/Repository/Room26。
- 仍仅三语、无新依赖、无离屏挖洞；新增单测和全模块 test，Release Lint Vital 与签名/版本/ABI 核验。设备登录态、审批/键盘与迁移交互由维护者测试，不能标为自动验证通过。完整改动与上游重套清单记 CHANGES/FEATURES，保留 Readability Apache-2.0 署名。

## F013 搜索补充与后台修复（2026-10-19，当前批次）

- 当前仍为 2.5.6-work.4 / 197；和 F013/F014 一起交付 ARM64、x86_64、Universal 签名 Release 与完整源码。目录 artifacts/2.5.6-work.4/F013-F014-search-background-release-20261019/。不生成 Debug，不 commit/tag/push/上传，不操作设备或真实账号/API。
- 按 DeepSeek → AnySearch 顺序追加搜索类型、TYPES、getService 和设置编辑器；DEFAULT 仍是 Bing，原20项不重排。两者均为单个类型提供 search/scrape，Key 不进URL或错误，匿名 AnySearch 不带Authorization。新类型所有参数有默认值，serial deepseek/anysearch 不得改。
- 后台只在共享生成漏斗/前台服务/请求日志修复：25分钟 PARTIAL_WAKE_LOCK 随任务续租、最后任务释放；原 Job 的子watchdog用elapsedRealtime作20分钟截止，先addError再cancel。keepAliveInBackground=false、GenerationLoop、provider与搜索timeout/await均不改。
- 日志 durationMs 用uptimeMillis，suspendedMs默认0，两处显示复用三语休眠格式。全模块JVM测试130套件/865项全绿，不替代真实搜索、锁屏、厂商冻结、登录态、覆盖安装和设备交互验收。
- 本地 Release 已构建完成：`:app:assembleRelease` 成功且 Release Lint Vital 通过；三个签名 APK 与 1918 文件源码 ZIP 已在上述 artifacts 目录完成校验。当前仍不提交、不打标签、不推送、不上传。

## F013 补充五至七（2026-10-20，覆盖此前本地打包号）

- 当前本地版本 `2.5.6-work.5 / 198`；`2.5.6-work.4 / 197` 未公开，合并其工作区增量。交付 ARM64、x86_64、Universal 签名 Release 与完整源码，目录 `artifacts/2.5.6-work.5/F013-browser-cookies-desktop-release-20261020/`；不生成 Debug，不提交/打标签/推送/上传，不操作设备、真实账号或外部搜索服务。
- 补充五设置页提供浏览器工具开关、过滤、默认模式与超时；群组浏览器隔离/隐藏规则仍保留，审批风险级不变。
- 补充六只在 Settings 增加带默认值的 `browserVisitedHosts`；仅记录归一化 host，最多 200 条并节流，禁止保留完整 URL。Cookie UI 不显示值；全量确认文案明确网页登录态和 DeepSeek 供应商凭证分离。WebView 无法枚举 Path/Domain，单站清除只承诺尽力而为；不得读取 WebView Cookie 数据库，也不改变 acceptCookie 配置。
- 补充七桌面 viewport JS 仅改 viewport 元素及根元素宽度，桌面模式加载完成后运行并延迟 300ms 补一次，手机模式不注入；不改 CredentialFilter/请求权限。聊天面板折叠为 ≤48dp 右下角球，错误状态点提示，展开布局保留；standalone 不显示。
- 全模块 `test` 与 Release Kotlin 编译已通过（131套件/870项，0失败/错误/跳过）；`:app:assembleRelease` 与 Release Lint Vital 也通过。本机未运行设备/真实站点验收，Cookie 重启持久性与单站实际删除、桌面布局及遮挡仍由维护者验证。资源只允许英文/简中/繁中，不新增依赖。
- 三个签名 Release 与源码 ZIP 已在该目录完成校验；ZIP 含 1924 个文件（包含子模块），APK 为 `me.rerere.rikkahub.plus / 2.5.6-work.5 / 198`，SHA-256 清单与包体验证文件随包保存。Debug APK 未生成/修改。源码目前未提交、无本批 SHA；维持工作区变更。将来上游重套需关注 PreferencesStore 的独立站点记录键、BrowserDataCleaner 与 Cookies 页面、BrowserDesktopViewport、浏览器宿主生命周期和迷你面板布局。回退不能删除已持久化 Settings 字段或覆盖此前 F013/F014、搜索与后台修复。

## 合并上游 3.1.0 冲突修复（2026-10-21，覆盖历史本地版本口径）

- 当前目标 `3.1.0-work.1 / 199`，上游底本固定为 `3.1.0` 标签，包含 `3.0.0` 累计更新。Git merge 仍未提交；不生成中间 APK，不提交/打标签/推送，不操作设备或真实账号。
- 按维护者新提供的冲突修复包应用 28 个文件，移除清单中的 7 个文件和旧 `liquidglass/` 模块；模块备份位于 `artifacts/3.1.0-work.1/conflict-fix-20261021/removed-liquidglass/`。包内漏了 `AssistantPage.kt` / `AssistantBasicPage.kt`，本批只合并其 import、不改页面逻辑。
- 五个文件暂取包内上游占位：`ChatPage` / `ChatInput` / `ChatDrawer` / `FilesPicker` / `AssistantMemoryPage`。群组、浏览器面板、记忆分组/迁移 UI 当前不完整；不能标为阶段一或整版完成，更不能打正式包交付。
- 本轮只做冲突消解、编译与测试定位并完整回传报错，不自行补齐缺失接口或重放五个页面。记忆扩展及 UI 重放等待后续指令。
- 保留旧序列化字段、三语、品牌图标、F007、ask_user 恒确认、空闲 watchdog 与 F009 拒绝链；不得因删旧背景或 sponsor 连带删除这些设施。完整日志及剩余错误归档到本批 artifacts 目录。
- 本批结果：28 文件逐一匹配附件；Git 未解决项和 Kotlin 冲突标记均为0。ai/ui/search/mediagen 编译通过，AI Debug测试44套件/337项通过；App编译失败（918诊断/46文件，含110条语法级联），App测试未执行。占位文件仍残留旧代码，并非干净上游版本；按任务书停在完整报错回传，不以冲突清零冒称已能运行。后续先读本批 BUILD-REPORT.md 与原始日志，再按维护者指令修复。

## 合并上游 3.1.0 冲突修复 v2（2026-10-21，覆盖上一段临时页面状态）

- 当前仍为 `3.1.0-work.1 / 199`，merge未提交。仅应用v2的18个Kotlin文件、可恢复暂存旧UI及编译回传；本轮不出任何APK或源码ZIP，不提交/打标签/推送，不操作设备或真实账号。顶部“不出包”覆盖附件末尾“零错后assembleDebug装机”的条件建议，维护者仍要求最终统一只出一次包。
- ChatDrawer / ChatPage / ChatInput / AssistantDetailVM / SettingPreferencesGeneralPage / AssistantMemoryPage 本次均逐字匹配3.1.0标签，已不再是v1的残缺混合版；18文件全部哈希匹配v2附件。不要把占位页面当成完整fork功能已恢复。
- **19文件只移动、不删除**：17个群组文件移至 `_parked/ui-pages-group/`，保留components/detail层级；两个旧记忆选择器移至 `_parked/ui-components/`。`GroupChatContext.kt` 原地原内容保留。RouteActivity去群组注册、保留Screen.Group*定义，DI去GroupVM；数据/服务/Room不变。以后不得删除_parked，须按文件记忆和新接口重写后恢复。
- 本次App Kotlin编译：**93条带位置诊断/23文件，语法错误0**，较v1的918/46与110条语法诊断明显下降，达到“200以内”目标，**仍未通过编译**。全日志、errors.log、前10文件及所有文件统计在 `artifacts/3.1.0-work.1/conflict-fix-v2-20261021/`；本轮未重跑AI单测，App测试未执行，不以旧测试结果冒称整版验收通过。
- 六个上游页仍需fork类型适配；其他剩余问题包括WebViewState跨模块internal访问、旧组件import、工作区/搜索重复声明、助手页旧记忆类型残留等。本轮按指令只回传，不扩展修复范围。阶段二记忆、阶段三完整UI和最终统一出包仍待指令。
- v2逐文件范围检查确认核心AI/数据/服务/Settings及API配置不变；不得恢复SettingsStore快照update、不得给MemoryRepository补有损row-memory兼容层、不得删改liquidCompatMode/useAppIconStyleLoadingIndicator。保留三语、品牌/F007/F004/F009/watchdog。覆盖与移动前41文件和原index取证在本批before/与before-git-index，禁止用它们整树回滚或覆盖merge/index。

## 合并上游 3.1.0 编译修复 v3（2026-10-21，覆盖历史临时不出包口径）

- 当前仍为 `3.1.0-work.1 / 199`，合并固定在3.1.0标签，不追新master。维护者最新指示“如果出包，就出debug，继续”：仅本轮一次ARM64 Debug、包名`me.rerere.rikkahub.debug`，不Release、不使用Release签名、不新建源码ZIP、不commit/tag/push/上传，不操作设备或真实账号；不能用buildAll。
- v3初次36个Kotlin文件全部匹配附件（22变化/14原本一致），仍剩12条编译诊断；明确告知后追加9文件同范围补漏（旧组件import、formItem、三语目标token资源），最终相对v2变化26个源码/资源文件。精确附件应用和最终补漏核验分开保存，不声称最终36文件仍全部等于原包。
- `:app:compileDebugKotlin`成功（4分33秒，带位置错误0、仍有弃用警告）。AI测试复用通过结果；App测试在`:app:compileDebugUnitTestKotlin`失败，4文件82诊断（MemoryImportSourcesTest/BackgroundEffectTest/GroupTest/GroupConversationListTest），用例未执行。不得删除/停用旧测试或补有损row-memory兼容API来凑绿，待对应功能适配后恢复全量测试。
- **升级重套新增项**：`ui/.../webview/WebView.kt`的WebViewState八个setter公开可写；不要被下次上游覆盖回internal。`:ui/components/`实现不改。旧LIQUID暂使用上游GLASS/Haze，复制助手暂使用上游Boolean文件记忆复制；完整F006/F010及群组/记忆/输入框/浏览器入口尚未恢复。
- v3核验19个parked文件、GroupChatContext、核心AI/数据/服务/Settings/数据库与API配置均较v2未变；F007、F004 HITL/OR、F009拒绝及常驻错误、watchdog/旧偏好字段保留，app/ui/search仅values/values-zh/values-zh-rTW。编译成功不等于启动、保数据迁移或阶段一/二/三验收完成。
- 日志/恢复材料位于`artifacts/3.1.0-work.1/compile-fix-v3-20261021/`；源码本批未提交，逐文件对照before/反向恢复，单独撤补漏用after-package/。不得整树reset/checkout/覆盖index，也不得直接移回parked旧页以消除旧测试报错。全仓既有Settings.kt末尾空行提示与本批范围检查应分开报告。
- 本轮唯一ARM64 Debug已构建并核验（9分31秒，83,563,821 bytes），交付文件为上述目录中的`RikkaHub.Work-3.1.0-work.1-arm64-v8a-debug.apk`；原Debug证书未变、三语/WASM/ZIP/版本/包名/ABI通过，三个旧Release未改。该Debug包与Release独立数据目录，不能把Debug安装成功当成Release升级数据验收；启动和真实DB26→31仍未设备验证。后续不要未经新指令再重复出包。

## 阶段二 F006 / F016（2026-10-23，覆盖上述临时玻璃及记忆UI状态）

- 保持 `3.1.0-work.1 / 199`，按01→02依次实施，01完成已独立编译。当前授权合并两项仅出一次ARM64 Debug到 `artifacts/3.1.0-work.1/stage2-F006-F016-20261021/`；不Release、不新源码ZIP、不提交/标签/上传，不操作设备、模拟器、真实账号。不要因包内旧号改成work.2/200。
- F006恢复qmdeve及隔离宿主，UI仅玻璃/模糊；旧GLASS枚举与liquidCompatMode保留，后者不控制渲染。API<33及熔断回退Haze模糊；采样源、玻璃、输入为兄弟层，群组页仍parked。只保留应用身份图标的原图，不回退其他上游图标。
- F016新增Room32行式表及手写31→32迁移，memory_file schema和原工具契约不变，迁移只改profile的stated标记且保留文件/时间，重复执行不重复。`memory_tool`只写行式；整理器与文件工具只写文件库。整理器必须只读行式最多200条用于判重，不实施可选转录标记。主对话行式最多展示100条不删数据，迁移历史仍可在做梦页查看。
- 以维护者新版§5及直接选择为准：**enableMemory即注册memory_tool，空库也注册**；DeepSeek Web仍拒绝整项，只放行文件read/list并显式拒绝四个文件写入，沿用原无solution链接错误卡片。scope仅复用assistant.memoryId/memoryScope，编辑删除限定scope。两Tab共用分组，关闭记忆禁用内容页但不删除存量。
- App编译通过，AI337项、定向JVM92项均绿；本地真实迁移函数SQLite/JDBC夹具3场景13断言通过，但不是Android/Room验证。全量App测试仍因MemoryImportSourcesTest/GroupTest/GroupConversationListTest编译失败，普通androidTest也有旧接口阻断，均未删除/屏蔽；两份新迁移测试已独立编译，未运行设备。
- CHANGES/FEATURES显著记录本批；最终包体校验与待设备清单放交付说明。19个parked文件不恢复、不改GroupChatContext/群组模型；F010/F014迁移多选、输入框审批/浏览器等第三阶段UI依然待做，不把本批编译或出包称为整版合并完成。
- 本批唯一ARM64 Debug已构建成功（1分53秒，87,868,689 bytes），位于上述目录的`RikkaHub.Work-3.1.0-work.1-arm64-v8a-debug.apk`；199/work.1、debug包名、原Debug证书、三语、ARM64-only、WASM、ZIP CRC及原应用图标均核验。旧v3交付包及16个其他输出APK的哈希/时间不变；不再重复构建，下一步仅维护者设备验收与后续阶段指令。Debug独立数据目录，不能据其安装成功声称Release覆盖升级通过。

## 阶段二遗留三项修正（2026-10-24）

- 保持 `3.1.0-work.1 / 199`，仅补 F016 多选删除与 F009 登录页/JSON 崩溃修复；不改变版本号，不构建 Release，不提交、打标签、推送或上传 GitHub，不操作设备、模拟器、真实账号或联网登录。
- F016 选择态必须由记忆行长按进入；顶栏显示数量并提供全选/取消全选、关闭、批量删除；选中行高亮。删除只调用当前 scope 的 `MemoryEntity` 批量 SQL，不触碰 `memory_file`；普通点击继续编辑。
- F009 登录页必须保留原 `shouldInterceptRequest` 凭证捕获逻辑；仅新增主框架 Loading/Done/Failed、网络/HTTP 错误、重试、代理提示与去 `; wv` UA。DeepSeek PoW/session JSON 只允许安全 `JsonObject` 解包，`JsonNull` 转为可读错误，不回显响应体或凭据；不改请求路径、请求头、PoW 算法和 SSE 解析。
- 资源目录继续只保留 `values`、`values-zh`、`values-zh-rTW`。验证需区分 JVM/编译证据和设备/真实登录证据；未进行设备、WebView 网络、真实账号或快速/思考模式真实对话验收。
- 本批交付前只允许一次 `:app:assembleDebug`，构建输出限定 ARM64；源码 ZIP 排除 `.git`、构建缓存、`artifacts`、本地配置和密钥。不要整树 `reset/checkout`，不要覆盖 Git index，不要删除 `_parked/`。
- 当前验证：主源码编译通过，AI 45套件/347项与App专项9套件/93项全部通过；两份迁移Android测试源码独立编译通过。全量App测试仍停在三个旧测试文件的73条编译诊断，未运行用例。日志保存在 `artifacts/3.1.0-work.1/stage2-F006-F016-fix-20261024/`；不得把专项通过写成全量或设备验收通过。
- 本批唯一ARM64 Debug已完成（20秒，87,868,689 bytes），APK的199/work.1、debug包名、原Debug证书、三语、WASM、CRC与原应用图标已核验；19个其他旧APK和19个parked文件未改，HEAD/MERGE_HEAD/index不变。源码ZIP收尾只更新台账和交付材料，不再重复构建；后续仍需维护者设备验收及第三阶段UI指令。

## 记忆页 UI 回归与玻璃诊断（2026-10-24，覆盖前批已交付状态）

- 本轮仍为 `3.1.0-work.1 / 199`，产品只改 `AssistantMemoryPage.kt`、`SettingPreferencesGeneralPage.kt`及三份strings；保持普通卡片可辨识、列表五行省略、全文编辑与多选删除原逻辑。繁中补13条，诊断三语各加3条，最终每份2020条，既有翻译值不变。
- 玻璃仅加可见状态，不改 `shouldUseNativeLiquidGlass`、`LiquidGlassChatHost`、熔断器或库内渲染，不加重试/开关。active文案依据SDK/配置/熔断判断，不当作设备视觉实测。暂不处理玻璃本身的失败原因。
- 只在新目录 `artifacts/3.1.0-work.1/stage2-memory-ui-glass-diagnostic-20261024/`统一出一次ARM64 Debug与完整源码；此前各包保持原样。不Release、不commit/tag/push/上传、不操作设备/模拟器或真实账号。
- V1～V8/V10须由维护者实机验证；编译和AI347/App专项93的当前结果单独记录，3个旧测试文件不删除/注释/Ignore，不把上批日志当本轮重跑。第三阶段群组、迁移选择器、审批/浏览器入口等仍不在本单范围。
- 本轮App主源码编译通过，AI45套件/347项和App专项9套件/93项均已实际重新执行通过；两份迁移Android测试源码编译通过、未运行Android。全量App本批未复跑，已知阻塞的三份旧测试源码保持不变，不宣称整版验收通过。
- 本轮唯一ARM64 Debug已完成（8秒，89,171,690 bytes），199/work.1、原Debug证书/图标、三语/ABI/WASM/CRC均核验，20个其他旧APK不变。源码ZIP随本批交付，不再重复出包；下一步由维护者完成V1～V8/V10实机验收并回传玻璃诊断文字。

## F006 玻璃底部遮罩修正（2026-10-26，覆盖前批只做诊断的范围）

- 仍保持 `3.1.0-work.1 / 199`，产品只改 `ChatInput.kt` 的遮罩分支及必要import/Insets捕获；`forceLiquidGlass` 为true时仅遮系统导航栏高度，输入框背后不画渐变，false时原渐变逐字保留（仅分支缩进变化）。参数、haze、圆角、尺寸/bounds回调及布局不动。
- 不改 `shouldUseNativeLiquidGlass`、`LiquidGlassChatHost`、`liquidglass/`、熔断器或诊断状态；无新字符串、开关或语言。19个parked及三份旧编译失败测试不删除、注释或Ignore。上游升级需重套 `ChatInput.kt` 的遮罩分支及导航栏Insets捕获，保留非玻璃原渐变。
- 只在 `artifacts/3.1.0-work.1/stage2-glass-scrim-fix-20261026/` 出一次ARM64 Debug与完整源码ZIP；原Debug证书和应用图标保留。不Release、不commit/tag/push/上传，不操作设备/模拟器、真实账号或联网登录；不执行附件中下一轮的tint参数试验。
- 全量App旧测试本轮不复跑/屏蔽，不宣称整版验收完成。V3～V9均需维护者实机验证，V3/V4务必先设背景图或启用渐变；纯色背景细节有限。active诊断仅是配置/SDK/熔断判据，不是宿主挂载或屏幕效果的测量证据。
- 本轮App主源码编译通过，AI45套件/347项与App专项9套件/93项均实际运行通过，0失败/错误/跳过；两份Android迁移测试源码独立编译通过、未运行设备。范围核验仅ChatInput及三份台账变化，其余2097个源码文件、19个parked和Git index/HEAD/MERGE_HEAD保持不变。
- 本轮唯一ARM64 Debug已完成（1分50秒，89,171,690 bytes），版本199/work.1、原Debug证书/图标、三语/ABI/WASM/CRC均通过核验，21个其他既有APK未变。源码ZIP随本批交付，不再重复构建；后续由维护者进行有背景图/渐变条件下的V3～V9设备验收。

## F006 玻璃尺寸与折射参数修正（2026-10-26，承接遮罩修正，覆盖前批“只做遮罩”的范围）

- 版本保持 `3.1.0-work.1 / 199`。本批仅改 `liquidglass/.../LiquidGlassView.java` 与 `LiquidGlassInputBackground.kt`：视图尺寸改变刷新配置，运行时宽/高无效不再写屏幕尺寸；构造期初始化 fallback 保留。宿主 bounds 后刷新配置并记录 `bounds/glass/conf/boundsW/boundsH`；折射高度/偏移按输入栏高度缩放，玻璃档设 blur radius 0（库setter限幅到0.01，shader路径不会应用Gaussian blur）。
- 保持 `ChatInput.kt` 遮罩分支、玻璃判据、三层宿主和GONE策略、熔断、Haze回退、版本、三语、19个parked及旧阻塞测试。日志只在运行设备的下一次绘制前产生；未执行 adb、未获得真实 `conf/glass` 数值。未执行修正单下一轮参数实验。
- 本批唯一ARM64 Debug与完整源码ZIP位于 `artifacts/3.1.0-work.1/stage2-glass-size-refraction-fix-20261026/`；不Release、不commit/tag/push/上传、不操作设备或真实账号。源码与APK校验结果以本目录DELIVERY为准。
- App Kotlin主源码编译通过；AI45套件/347项与App专项9套件/93项通过，均0失败/错误/跳过。唯一ARM64 Debug和完整源码ZIP已核验，详细结果见本批 `DELIVERY.md`。全量App旧测试本批未复跑/屏蔽，三个已知阻塞测试文件保持不变；不宣称整版验收通过。V2～V9仍需维护者实机验证，并记录实际尺寸日志。

## 群组模式残留根因修正（2026-10-27，覆盖旧模式门控）

- 使用维护者重新提供的ZIP，作废的两份独立修正单不再作为执行依据。保持 `3.1.0-work.1 / 199`；仅四个产品文件：ChatPage/SettingPreferencesUIPage去掉模式限制，SettingsNormalization暂时强制CHAT（含阶段三移除TODO），SettingPreferencesGeneralPage复用玻璃判据显示active。
- 从本批起uiMode读盘/更新归一化固定CHAT，群组模式在阶段三恢复。保留Settings字段/枚举/default、群组/组员/标签/工作区绑定数据；不动19个parked、ChatMessage群上下文及死代码组件。ChatInput遮罩、LiquidGlassView尺寸刷新、宿主参数与日志、四项玻璃判据/三层结构/GONE、熔断和Haze回退保持原样。
- 阶段三清单：①删强制CHAT归一化；②按当时设计重新评估页面模式逻辑；③恢复19个parked文件、rememberGroupVM、8条路由、抽屉/内容入口；④重接ModeSwitcher；⑤修复MemoryImportSourcesTest/GroupTest/GroupConversationListTest三份旧测试。本批只记录，不提前恢复。
- 新目录 `artifacts/3.1.0-work.1/stage2-glass-group-mode-root-cause-20261026/`统一交付一次ARM64 Debug及完整源码ZIP，保留原证书/应用身份图标/三语。App编译、AI45套件/347项和App专项12套件/117项均通过；专项含5项模式归一化回归及原设置字段/存储测试。两份迁移Android测试仅源码编译通过。唯一Debug构建48秒成功，89,171,690 bytes，版本/签名/图标/ABI/三语/WASM/CRC核验通过，23个其他旧APK不变。源码逐文件校验随本批交付；不再重复构建。不以设置诊断替代气泡开关交互、bounds/glass/conf运行日志和视觉验证。全量App旧测试本批未复跑/屏蔽，仍有既有阻塞；不Release、不commit/tag/push/上传、不操作设备或真实账号。

## 阶段三① 群组地基（2026-10-27，采用新版任务包及补充一）

- 源码核对补差：ToastType实际位于me.rerere.ui.toast，GroupMemberPage/GroupPage相应更新import；旧NewMemberDialog缺少头像编辑，复用UIAvatar.onUpdate补齐任务书V7。无共享组件改动或新增依赖。
- 保持 `3.1.0-work.1 / 199`。恢复八个基础文件：GroupVM、GroupListLayout、GroupMemberPage、GroupPage、GroupComponents、GroupDialogs、GroupConfigDialogs、GroupBackground；其余十一份parked留待后续。只接GroupMembers路由与设置通用组员入口，GroupPage虽编译但不开放群组/配置；唯一rememberGroupVM复用原定义，DI使用六个原构造参数。
- MemoryRepository补群聊前缀、两个scopeOfChatGroup重载与scopeOf(memoryGroupId)纯函数，严格兼容grp:<gid>、grp:<gid>:<cid>与g:<id>。moveAllRowMemories传ids=null、move=true，不改migrateRowMemories签名。GroupVM两处移动、三处复制、五处删除适配；复制/删除各自同时处理行式与文件式，失败回滚独立尝试两库清理。
- SettingsNormalization强制CHAT及TODO保持一个字不变，包③再解除；不改Settings/Group/GroupMember/GroupMemberRef与Room32，不碰ChatService/ChatToolFactory/ChatDrawer/ChatPage/GroupChatContext或F006。旧三份测试不删、不注释、不Ignore；实际诊断如实报告，不为对齐数量改测试。
- 三语各加唯一组员入口说明key，均2021条；保留原桌面/关于页应用身份图标与Debug证书。仅一次ARM64 Debug与完整源码ZIP，放在artifacts/3.1.0-work.1/stage3-01-group-foundation-20261027/，不Release、不commit/tag/push/上传、不操作设备或真实账号。沿用AI347/App117测试基线并新增群组记忆兼容回归，实际结果与SHA-256详见本批DELIVERY；V3～V12均需维护者实机验证。
- 本批App主源码编译通过，AI45套件/347项与App专项13套件/121项（原117+新增4）全部通过，无失败/错误/跳过；两份Android迁移测试仅源码编译。全量App编译实际剩MemoryImportSourcesTest9条和GroupConversationListTest31条，共两文件40条诊断；GroupTest已无编译诊断，但全量测试尚未执行。不得继续引用此前“三文件73条”作为本轮实测，不为对齐任务书预期制造错误或删测试。
- 本批唯一ARM64 Debug已完成（1分25秒，87,868,689 bytes），原证书/应用身份图标、版本/包名/应用名、三语/ABI/WASM/群组类/CRC核验通过，61个其他历史安装包未变。完整源码与本批DELIVERY/清单一并交付，不再重复构建；Git合并状态和index保持原样。下一步为包②，包③才解除临时CHAT；不得将源码恢复/专项通过宣称为V3～V12实机验收通过。

## 阶段三 · 当前约定（2026-10-28，优先于上述所有阶段三旧口径）

**阶段三 = 把 2.5.6 的群组 / 审批 / 记忆迁移 / 浏览器 UI 在 3.1.0 架构上重建**，分 5 包：

| 包 | 内容 | 状态 |
|---|---|---|
| ① 群组地基 | `MemoryRepository` 3 个 scope 纯函数 + 8 文件归位 + 设置页「组员」 | ✅ 已核对 |
| ② 群组配置页 | 6 文件归位 + `GroupMemoryPage` 重写 + 7 路由 + 设置页「群组设置」 | ✅ 已核对 |
| ③ 群聊 | `Group.toInputAssistant()` + `ChatInput.groupMode` + `ChatPage` 分流 + `GroupChatContent` + 抽屉 `ModeSwitcher` | ✅ 已核对（含 UI 修正 §03） |
| **④ 记忆选择器** | `MemoryPickerDialog` + `MemorySourcePickerDialog` + 3 处接线 + 修 2 份旧测试 + **引用计数 2 行** | ✅ 已完成 |
| ⑤ 样式收尾 | `ChatPage.kt`（已 1,064 行）拆分、余下样式与文案 | ⏳ |

### 本包（④）当前口径

- 基线 **`3.1.0-work.1` / versionCode 199**（Debug，不发布）
- 🔴 **`AssistantMemory` 类型已不存在** → 用 `RowMemory`（行式）/ `MemoryFile`（文件式）。`RouteActivity.Screen.AssistantMemory` 是同名导航路由，别混
- 🔴 **`MemoryDAO` = 文件式，`MemoryEntityDAO` = 行式**（3.1.0 拆成两个 DAO）
- 🔴 `g:` 前缀只能收敛成常量，**产出字符串必须逐字节不变**（否则老分组记忆全部失联）
- 🔴 `memoryIds` / `ids` 空集合 = **一条都不搬**，不等于全选
- 🔴 切归属顺序：**先 `migrateRowMemories`、后切 settings**
- 🔴 文件式记忆只能**整桶**复制/搬（`copyFiles` / `deleteFilesOfAssistant`），不做按条
- **零新增语言 key**（`memory_picker_*` 14 条 + `memory_import_*` 7 条三份全在）
- 不删 / 不注释 / 不 `@Ignore` 任何测试，不改断言

### 3.1.0 迁移后踩过的三个坑（别再犯）

1. **`FormItem` / `SuggestionChip` 等**：3.1.0 把一批组件迁到 `:ui` 模块，原来靠 `rikkahub.ui.components.ui.*` 通配 import 拿到的符号**全部要显式 import**
2. **`ToastType` 在 `me.rerere.ui.toast`**，不是 `com.dokar.sonner`
3. **`ChatInput` 的群聊支持在合并时丢过一次**：`groupMode` / `reasoningAvailable` 两个可选参数必须存在（包③ 已补回）

### 发版

- `3.1.0-work.1` **不单独发布**
- 阶段三 5 包全完成后 → 合并上游 **3.1.1** → 发 **`3.1.1-work.1` / versionCode 200**

## 阶段三② 群组配置页（2026-10-27，承接阶段三①）

- 保持 3.1.0-work.1 / 199；只恢复 GroupConfigPage、GroupCompressionSettings 和五个 detail 页，共七个文件，其中 GroupMemoryPage 按 F016 行式接口重写。余下 GroupChatContent、GroupDrawer、MemoryPickerDialog、MemorySourcePickerDialog 四份 parked 保留。
- 新增七条 Nav3 entry，复用 key 参数，不改 Screen 定义；设置通用追加群组设置，HugeIcons.UserMultiple 已在本地依赖核实存在。三语各新增唯一 setting_page_groups_desc，均2022条，无其他语言或依赖。
- ItemizedMemoryTab 只改 private → internal，函数体不动；原助手页的多选工具栏不在 Tab 中，因此新群组页单独补齐全选/取消、返回清选与批量删除，确认正文复用 assistant_page_memory_delete_selected_confirm。群会话校验及 scopeOfChatGroup 两参隔离保留，不做导入、不改文件记忆。
- ToastType、SkillManager/SkillMetadata、FormItem 和 OutlinedNumberInput 均按共享模块实际路径导入；扩展使用三个 extension_selector_tab_*。首轮编译的数值输入错误是 import 偏移，只适配恢复文件，不改组件实现。
- Settings/Group/GroupMember/GroupMemberRef/Room32、SettingsNormalization 的 CHAT 和TODO、ChatPage/ChatService/ChatToolFactory/ChatDrawer/GroupChatContext、F006/图标/Debug证书及三份旧测试保持本批前状态。校验受保护文件用 before 哈希，不能把已存在的merge变更误判为本批改动；DAO合法旧方法名不删。
- 只在 artifacts/3.1.0-work.1/stage3-02-group-config/ 统一出一次ARM64 Debug及完整源码ZIP；ZIP包含APK/DELIVERY/APK哈希，显式UTF-8文件名并保留软链。源码ZIP最终哈希在包外记录，不循环嵌入。不Release、不commit/tag/push/上传，不操作设备或真实账号。V13～V22仍需维护者实机验证；“开始聊天”本批仅选择群和返回，群聊及模式切换到包③恢复。

## 阶段三④记忆选择器交付（2026-10-28）

- 保持 `3.1.0-work.1 / 199`，仅交付 ARM64 Debug APK 和完整源码 ZIP；APK 单独放在本批 artifact 目录，源码 ZIP 根目录包含 `DELIVERY.md`，不把 APK 塞进源码 ZIP。
- 恢复行式记忆多选与导入 UI，接入助手复制、记忆归属切换、助手记忆页和群聊会话记忆页；助手复制仍强制私有桶，空选择不复制条目。Markdown 文件记忆只整桶复制/迁移。
- 群组旧桶迁移同时搬行式记忆和 Markdown 文件；`g:` scope 值不变。引用胶囊只在含 `UrlCitation` 时显示，数量也只统计 URL 引用。
- 测试适配：`autoConsolidateMemory` 不是 Group/GroupMember 配置项，按默认值策略列为 intentionally unset；旧群桶整桶迁移测试按本包新增的“文件随行记忆迁移”语义更新对应断言。其余测试断言不改。
- 设备交互与视觉验收由维护者安装本批 APK 后完成；不 Release、不 commit/tag/push/上传，不操作设备或真实账号。语言资源只保留 `values`、`values-zh`、`values-zh-rTW`。

## 当前批次（2026-10-30）

**阶段三⑥三修正单：启动竞态与标准开关回滚**

| 项 | 内容 |
|---|---|
| **设置占位保护** | `RouteActivity.AppRoutes()` 在 `settings.init` 时提前返回，不能在 `Settings.dummy()` 阶段创建起始页面或导航栈；真实设置加载后才按 `uiMode` 选择聊天/群组入口。 |
| **会话占位保护** | `ChatVM` 的 `conversationLoaded` 只有 `initializeConversation` 完成（包括异常 finally）后才为 true；`ChatPage` 仅在 `conversationLoaded && !setting.init` 时按真实会话类型同步 `uiMode`。 |
| **标准开关** | 恢复 `CardGroupScope.switchItem` 的 `colors` 参数和设置页 `switchItem(colors = itemColors)` 调用；不要把有效的统一行改回裸 `Switch`。 |

- 红线：占位设置期间不写任何设置；未初始化会话期间不使用 `assistantId` / `isGroupChat()` 回写模式；不恢复无条件 `UiMode` 常量写入。
- 版本保持 `3.1.0-work.1 / 199`，数据库仍为 32；本批不新增依赖、语言 key 或 schema，不提交/tag/push/发布，不操作设备或真实账号。
- `:app:compileDebugKotlin`、`:app:testDebugUnitTest`、`:app:assembleDebug` 已通过；本批 APK、源码 ZIP 和 SHA-256 记录追加到根 `DELIVERY.md`。

## 前一批（2026-10-30）

**阶段三⑥二修正单：模式与会话对齐、DeepSeek UA 恢复与死参数清理**

| 项 | 内容 |
|---|---|
| **模式与会话对齐** | `RouteActivity` 群组模式冷启动只复用默认组最后一个群聊会话；无可复用会话进入 `Screen.Groups`，不得创建空群聊。`ChatPage` 只在目标类型变化时按 `conversation.isGroupChat()` 同步 `Settings.uiMode`，不得写回无条件常量。 |
| **DeepSeek UA** | 恢复 `settings.userAgentString` 对 `; wv` 与 `Version/4.0 ` 的清洗，同时记录 `UA raw` / `UA effective` / WebView 包；输入修复脚本、请求拦截和 token 解析不变。诊断条移至顶部。 |
| **CardGroup** | 删除 `CardGroupScope.switchItem` 的 `colors` 参数；实际需要自定义 `ListItemColors` 的内置工具行直接使用 `item`，保持原颜色。 |

- 版本保持 `3.1.0-work.1 / 199`，数据库仍为 32；三语资源仍仅 `values` / `values-zh` / `values-zh-rTW`，各 2,025 条。
- 本批不新增依赖、不改 schema、不提交、不打 tag、不推送、不发布、不操作设备或真实账号；只生成 ARM64 Debug APK 和不含 APK 的完整源码 ZIP。
- `:app:compileDebugKotlin` 已通过；测试、APK 和源码包的最终校验记录追加到本批 `DELIVERY.md`。

## 前一批（2026-10-29）

**阶段三⑥修正单：模式持久化、玻璃崩溃、DeepSeek 登录诊断与 UI 一致性审计**

| 项 | 内容 |
|---|---|
| **P0-1 模式持久化** | 删除按会话类型强制写回 `uiMode` 的路径；抽屉读取 `settings.uiMode`；保留 `ChatDrawer.kt` 中用户主动切换模式的写入；`GroupVM.kt` 改用 `state.group == null` 作为自动压缩提示判据 |
| **P0-2 玻璃崩溃** | `LiquidGlassView.updateConfig()` 捕获当前 `LiquidGlass` 实例，并在延迟回调中校验实例身份；不得改 `ensureGlass`、`removeGlass` 或渲染管线 |
| **P0-3 DeepSeek 登录白屏** | 只加 UA/WebView 包、控制台、页面完成探针和错误日志，以及白屏诊断条与系统浏览器出口；前一批保持原始 UA，后一批已恢复 UA 后处理；不拦请求、不改输入修复脚本 |
| **P1 UI 审计** | 只做有把握的行图标、分组标题和标准卡片 `switchItem` 统一；纯说明行、对话框/定制布局中的裸 `Switch` 记入 `DELIVERY.md` 存疑清单，不为追审计数字擅自改动 |

- 版本保持 `3.1.0-work.1 / 199`，数据库仍为 32；三语资源仍仅 `values` / `values-zh` / `values-zh-rTW`，各 2,025 条。
- `:app:compileDebugKotlin` 与 `:app:testDebugUnitTest` 已通过；本批再执行一次 `:app:assembleDebug`。只交付 ARM64 Debug APK 和不含 APK 的完整源码 ZIP。
- 不提交、不打 tag、不推送、不发布、不操作设备或真实账号。设备交互、DeepSeek 登录白屏诊断、系统浏览器出口及视觉一致性由维护者安装 APK 后验证。
- `liquidglass/.../LiquidGlassView.java` 的 fork 补丁已登记到 `FEATURES.md` 的上游升级需重做清单；仓库没有 `DEVELOPMENT.md`，不创建替代文件。

## F020后续当前约定（2026-11-18，优先于上述历史状态）

- 本批保持3.3.0-work.1 / 207、DB34，承接655f8517上的F020增量。先显式加载及Release Kotlin编译，再短上下文压缩；最终ARM64签名GitHub Release及精简源码ZIP，根含DELIVERY。旧交付保留；不自动commit/push/tag/发布。
- Runtime四态与三阶段、withReady不加载/重载、整轮mutex及finally消费pendingUnload；前台取消待卸载。后台30秒仅通知、用户点才卸载，脉搏会用时保留，无权限静默。无加载取消和群组胶囊；普通/玻璃单聊及脉搏胶囊共用同一加载协调器。
- 长按本地模型直达模型表单，API分支不改；仅本地1..16 K输入。模态由用户配置与实际引擎支持取交集，探测不得写Settings。物理内存只警告，availMem只规划上下文到512，F16/默认16K保持；下载空间不足在.part创建前拒绝。
- 唯一新增持久字段为设备级Settings.enableMemoryFusion=false；仅为上下文加min(SwapTotal/8,1GiB)，不进入物理内存门禁。三语完整说明，swap不可读/为0时禁用，记录Fusion及每轮ctx/VmSwap诊断。
- 同一insertCompressionCheckpoint按本地分1500/300、3000/500、6000/800、12000/1200预算及.65/.70/.75/.80阈值。按完整用户轮切窗、旧checkpoint计入、被替代历史不再计入；实际模板计数校验全部system/tools/prompt，压缩禁止底层静默裁历史，无法放入一整轮则失败不写checkpoint。一次只压一段，检查点插在windowEnd-1。
- API压缩全量输入、maxTokens=null、全局阈值、无字符估算/规则裁剪/长度限制保持；任务书params.maxTokens兜底示例不采用。16K阈值采用档表与C9的.75，C5写.7是文档矛盾。Usage来自native真实计数，释放applied前完成、Finish前发送，不改merge/sum，不持久化估算。
- 参考项目外rikkahub-agent固定a88f5854，llama.cpp固定b1b770d9且无源码修改；Kai/PalmClaw保留，不改脉搏调度。原21应用图标、仅三语与F004/F007/F009保持。
- 新产物目录artifacts/3.3.0-work.1/f020-followup-release-20261118/。源码排除产物/缓存/权重/凭据/实际llama.cpp，但须包含已有被Git跟踪的libsimple/proot六个jniLibs依赖；旧归档对.so的一刀切排除不再沿用。模型/手机/截图没有实测时必须标待验。
- 最终完整test/Release成功17分16秒；273套件1828项，1826通过/2缺语料跳过，含UP-TO-DATE复用。ARM64 APK21,668,645 bytes，原签名/207/非debuggable/三语2683key/原图标/WASM/CRC/native16KB与20JNI出口核验通过；最终源码集合与哈希记包外JSON。
