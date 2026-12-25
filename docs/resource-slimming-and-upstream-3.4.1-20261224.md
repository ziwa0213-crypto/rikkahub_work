# 资源瘦身与上游 3.4.1 合并

日期：2026-12-24（本地离线验证于 2026-12-25 完成）
目标版本：`3.4.1-work.1` / `versionCode 226`
数据库：DB35
渠道：仅 GitHub，不发布 Play

## 实施范围

- 在当前工作区合并固定上游 `3.4.1`（tag `52656fa1ff48e21381214b8e43e760e5a53d446d`）。本地合并起点为 `1416fe496e2477c93b32ffcd6754c33e939a19f5`，使用分支 `merge/upstream-3.4.1`，未提交、未推送、未打 tag。
- 固定保留花灯 `e5006f36` 与 Plus `a2cab03c` 的本地来源约束，维护者版号、DB35、签名、依赖、身份图标和个人构建菜单不改。
- 保留上游数据库索引恢复、工作区批量导入/导出、新建目录、浮层、消息索引损坏测试及砂糖酒馆供应商等合并内容；同时清理本批明确不再需要的 `floatingx` 依赖和供应商推广参数。

## st-runtime 资源瘦身

原先随 APK 打包的 `app/src/main/assets/st-runtime/` 已移出 APK，改为首次进入相关功能时从 GitHub 按需下载到应用私有目录：

- 下载地址固定到仓库提交 `3a66bc454d2cc83e9558004ef9ed2d8da4697207`。
- ZIP 大小固定为 `5,603,751` 字节，SHA-256 为 `fc0a43d12b083f13c87da0967678111f37e14f98aac3fc5a4de306c22195ed20`。
- 下载状态包含待下载、进度、已安装和失败重试；同一进程内用 Mutex 防止重复下载。
- 下载使用临时文件，安装到 `filesDir/st-runtime.partial` 后校验并原子替换为 `filesDir/st-runtime`，完成后写入 `.asset-sha256` 标记。
- 解压严格要求 `st-runtime/` 根目录，拒绝 `..`、`.`、反斜杠逃逸和目标目录外路径，防止 zip-slip；大小、哈希或入口文件不符合时整次安装失败并清理临时目录。
- WebView 酒馆运行时和 Node host 均从 `filesDir/st-runtime` 读取；Node 启动前会确保运行时可用。设置页提供状态、下载和重试入口。
- ZIP 下载包约 5.6 MB，解压后的运行时约 16 MB；因此 APK 体积减少，但首次使用需要网络并等待下载。

## 命理资源瘦身

删除 APK 内不再使用的四个旧资源：

- `de440s.bsp`
- `node-jhora-engine.js`
- `horoscope-engine.js`
- `lunar-engine.js`

`mingli/files.sha256` 现有 49 行；运行时路由和白名单同步移除上述模块。旧工作区如果仍残留这四个路径，校验只对这四个明确旧路径做兼容豁免；其它未知文件、篡改文件、符号链接和路径逃逸仍会拒绝，不会借此放宽完整性检查。

## 验证结果

实际执行的验证范围仅为 GitHub 变体、JVM 和格式检查：

```bash
./gradlew :app:compileGithubDebugKotlin :app:compileGithubReleaseKotlin :workspace:compileDebugKotlin --no-daemon --console=plain
./gradlew :app:testGithubDebugUnitTest :ai:testDebugUnitTest :search:testDebugUnitTest :speech:testDebugUnitTest :common:testDebugUnitTest :document:testDebugUnitTest :web:testDebugUnitTest :material3:testDebugUnitTest :ui:testDebugUnitTest :workspace:testDebugUnitTest :terminal:testDebugUnitTest :mediagen:testDebugUnitTest :oauth:testDebugUnitTest --rerun-tasks --no-daemon --console=plain
./gradlew spotlessCheck --no-daemon --console=plain
```

- GitHub Debug/Release Kotlin 与 Workspace Kotlin 编译：`BUILD SUCCESSFUL`。
- 13 个 JVM 测试任务：2,394 项，其中 2,391 通过、3 项跳过、0 失败、0 错误。
- 跳过项均为外部样本未提供：DeepSeek 真实归档、PDF 语料、固定 Node 官方归档夹具；未删除测试、未伪造样本。
- `spotlessCheck`：`BUILD SUCCESSFUL`。
- 仅记录并保留既有 Kotlin 弃用/未使用值、Web sourcemap/chunk 大小等警告，不把警告当作失败。

## 交付边界与备份警告

- 本批只完成源码、GitHub Debug/Release Kotlin 编译、13 模块 JVM、Spotless 和说明文件；**不执行 Play、Lint、assemble，不生成 APK/AAB 或源码 ZIP**。
- **不提交、不推送、不打 tag、不发布 Release**；当前 HEAD 未移动，合并内容仍在本地未提交状态。
- 新增的 `filesDir/st-runtime` 不在旧应用数据备份白名单内。迁移和备份验证完成前，请保留原始导入包/运行时导入包及完整应用数据；旧备份恢复后首次使用可能需要重新下载运行时。不要在确认备份可恢复前清除旧应用数据。
- 真机 WebView、首次下载、断网重试、Node 启动、工作区恢复、权限和真实供应商服务仍需维护者安装 GitHub 包后验收。
