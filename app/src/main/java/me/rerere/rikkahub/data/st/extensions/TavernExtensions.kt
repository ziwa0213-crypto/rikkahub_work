package me.rerere.rikkahub.data.st.extensions

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipFile

/**
 * SillyTavern 第三方扩展（third-party extensions）：安装 / 发现 / 路径解析。
 *
 * 设计依据（"先搜后做"结论，2026-09-22）：
 * - TauriTavern `docs/CurrentState/ThirdPartyExtensions.md`：兼容性的关键是
 *   "把 `/scripts/extensions/third-party/<folder>/<path>` 做成 WebView 可原生加载的真实端点"，
 *   而不是在 runtime 里解释扩展代码；
 * - TauriTavern `client_asset_paths.rs` 的路径安全规则（拒 `..` / `.` / 反斜杠 / 控制字符等）；
 * - 目录布局：所有扩展落在 `filesDir/tavern-extensions/third-party/<folder>/`。
 *
 * 资源 URL 契约（由 TavernRuntimeManager.interceptAsset 伺服）：
 *   /scripts/extensions/third-party/<folder>/<path> → 上述目录中的真实文件
 */

/** 第三方扩展根目录（相对 filesDir）。 */
const val TAVERN_EXTENSIONS_DIR = "tavern-extensions/third-party"

/** 安装包（zip）大小上限。 */
private const val MAX_ARCHIVE_BYTES = 64L * 1024 * 1024

/** 解压总量上限（防 zip 炸弹）。 */
private const val MAX_EXTRACT_BYTES = 256L * 1024 * 1024

/** 第三方扩展的静态信息（manifest.json 投影 + 目录名）。 */
data class TavernExtensionInfo(
    val folder: String,
    val displayName: String,
    val version: String,
    val author: String,
    val homePage: String,
    val js: String,
    val css: String,
    val loadingOrder: Int,
    val requires: List<String>,
    val hasManifest: Boolean,
    val optional: List<String> = emptyList(),
    val minimumClientVersion: String = "",
    val generateInterceptor: String = "",
    val hooks: Map<String, String> = emptyMap(),
) {
    val requiresNode: Boolean
        get() = requires.any {
            it.equals("node", ignoreCase = true) ||
                it.equals("server", ignoreCase = true) ||
                it.equals("extras", ignoreCase = true)
        } || normalizeExtensionFolderAlias(folder).contains("littlewhitebox")
}

/** 第三方扩展根目录。 */
fun extensionsBaseDir(context: Context): File = File(context.filesDir, TAVERN_EXTENSIONS_DIR)

// ============================================================
// 发现 / 列表
// ============================================================

/** 扫描已安装扩展（按加载顺序排序）。 */
fun listExtensions(context: Context): List<TavernExtensionInfo> =
    listExtensions(extensionsBaseDir(context))

/** 扫描已安装扩展（纯 JVM 可测版本：传入扩展根目录）。 */
fun listExtensions(baseDir: File): List<TavernExtensionInfo> {
    val dirs = baseDir.listFiles()
        ?.filter { it.isDirectory && !it.name.startsWith(".") }
        .orEmpty()
    return dirs.map { dir ->
        val manifest = File(dir, "manifest.json")
        val text = if (manifest.isFile && manifest.length() <= 512 * 1024) runCatching { manifest.readText() }.getOrDefault("") else ""
        parseManifest(dir.name, text) ?: TavernExtensionInfo(
            folder = dir.name,
            displayName = dir.name,
            version = "",
            author = "",
            homePage = "",
            js = "",
            css = "",
            loadingOrder = 100,
            requires = emptyList(),
            hasManifest = false,
        )
    }.sortedWith(compareBy({ it.loadingOrder }, { it.folder.lowercase() }))
}

/**
 * 解析 manifest.json（ST 契约：根必须是 JSON object）。
 *
 * 字段对齐 ST 1.18：`display_name` / `version` / `author` / `homePage` /
 * `js` / `css` / `loading_order` / `requires`。
 * 解析失败返回 null（调用方决定降级策略）。
 */
fun parseManifest(folder: String, text: String): TavernExtensionInfo? {
    if (text.isBlank()) return null
    val root = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: Exception) {
        null
    } ?: return null

    fun str(key: String): String = (root[key] as? JsonPrimitive)?.contentOrNull.orEmpty()

    val requires = (root["requires"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        ?.filter { it.isNotBlank() }
        .orEmpty()

    val optional = (root["optional"] as? JsonArray)
        ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        ?.filter { it.isNotBlank() }
        .orEmpty()

    val hooks = (root["hooks"] as? JsonObject)?.entries
        ?.mapNotNull { (k, v) ->
            val fn = (v as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            k to fn
        }
        ?.toMap()
        .orEmpty()

    return TavernExtensionInfo(
        folder = folder,
        displayName = str("display_name").ifBlank { folder },
        version = str("version"),
        author = str("author"),
        homePage = str("homePage").ifBlank { str("homepage") },
        js = str("js"),
        css = str("css"),
        loadingOrder = (root["loading_order"] as? JsonPrimitive)?.intOrNull ?: 100,
        requires = requires,
        hasManifest = true,
        optional = optional,
        minimumClientVersion = str("minimum_client_version").ifBlank { str("minimumClientVersion") },
        generateInterceptor = str("generate_interceptor").ifBlank { str("generateInterceptor") },
        hooks = hooks,
    )
}

// ============================================================
// 路径安全（对齐 TauriTavern client_asset_paths.rs 规则）
// ============================================================

/** 单个路径段是否安全（拒 `.` / `..` / 分隔符 / 控制字符 / Windows 保留字符）。 */
fun isSafeExtensionSegment(segment: String): Boolean =
    segment.isNotEmpty() &&
        segment != "." &&
        segment != ".." &&
        segment.none {
            it == '\\' || it == '/' || it == ':' || it == '*' || it == '?' ||
                it == '"' || it == '<' || it == '>' || it == '|' ||
                it.code < 0x20 || it.code == 0x7F
        }

/** 目录名净化：非法字符转 `_`；去首尾空白与点；空结果返回 null。 */
fun sanitizeFolderName(raw: String): String? {
    val cleaned = raw.trim().map { c ->
        if (c == '/' || c == '\\' || c == ':' || c == '*' || c == '?' ||
            c == '"' || c == '<' || c == '>' || c == '|'
        ) '_' else c
    }.joinToString("")
    val name = cleaned.trim().trim('.')
    return name.takeIf { it.isNotEmpty() }
}

private val EXTENSION_FOLDER_SUFFIX_REGEX =
    Regex("(?i)-(?:main|master|dev|release|v?\\d+(?:\\.\\d+)*(?:-[a-z0-9._-]+)?)$")

/**
 * 归一化扩展目录别名：剥离 GitHub 发行版 / 分支压缩包常见的 `-main`、`-master`、`-1.16`、`-v2.2.0` 等后缀，
 * 使扩展硬编码的 `/scripts/extensions/third-party/ST-Prompt-Template/...` 能命中解压后的 `ST-Prompt-Template-1.16` 目录。
 */
fun normalizeExtensionFolderAlias(folder: String): String =
    folder.trim().replace(EXTENSION_FOLDER_SUFFIX_REGEX, "").lowercase()

/**
 * 把 (folder, relativePath) 解析为扩展目录中的真实文件。
 * 若精确目录不存在，则按 [normalizeExtensionFolderAlias] 匹配同别名已安装目录。
 * 任何不安全输入或越界路径返回 null；目标不存在或不是文件返回 null。
 */
fun resolveExtensionFile(baseDir: File, folder: String, relativePath: String): File? {
    if (!isSafeExtensionSegment(folder)) return null
    val segs = relativePath.split('/').filter { it.isNotEmpty() }
    if (segs.isEmpty() || segs.any { !isSafeExtensionSegment(it) }) return null
    val relJoined = segs.joinToString("/")
    return try {
        val canonicalBase = baseDir.canonicalFile
        val directDir = File(baseDir, folder)
        val candidateDir = if (directDir.isDirectory) {
            directDir
        } else {
            val wantedAlias = normalizeExtensionFolderAlias(folder)
            baseDir.listFiles()
                ?.firstOrNull {
                    it.isDirectory &&
                        !it.name.startsWith(".") &&
                        isSafeExtensionSegment(it.name) &&
                        normalizeExtensionFolderAlias(it.name) == wantedAlias
                }
                ?: directDir
        }
        if (candidateDir.canonicalFile.parentFile != canonicalBase || candidateDir.canonicalFile.name != candidateDir.name) return null
        val target = File(candidateDir, relJoined).canonicalFile
        if (target != File(candidateDir.canonicalFile, relJoined)) return null
        target.takeIf { it.isFile }
    } catch (_: Exception) {
        null
    }
}

// ============================================================
// 运行时装载列表（runtime.js 消费）
// ============================================================

/**
 * 构建 runtime 注入用的扩展列表 JSON：
 * `[{folder, displayName, version, js, css}]`
 *
 * 过滤规则：无 manifest / 无 js / 被禁用 的扩展跳过；保持 [listExtensions] 的加载顺序。
 */
fun buildRuntimeExtensionsJson(
    extensions: List<TavernExtensionInfo>,
    disabled: Set<String>,
): String {
    val active = extensions.filter {
        it.hasManifest && it.js.isNotBlank() && it.folder !in disabled
    }
    return buildJsonArray {
        active.forEach { e ->
            add(
                buildJsonObject {
                    put("folder", e.folder)
                    put("displayName", e.displayName)
                    put("version", e.version)
                    put("author", e.author)
                    put("homePage", e.homePage)
                    put("js", e.js)
                    put("css", e.css)
                    put("loadingOrder", e.loadingOrder)
                    put("requires", buildJsonArray { e.requires.forEach { add(JsonPrimitive(it)) } })
                    put("optional", buildJsonArray { e.optional.forEach { add(JsonPrimitive(it)) } })
                    put("minimumClientVersion", e.minimumClientVersion)
                    put("generateInterceptor", e.generateInterceptor)
                    put("hooks", buildJsonObject { e.hooks.forEach { (k, v) -> put(k, v) } })
                }
            )
        }
    }.toString()
}

// ============================================================
// 安装（zip / URL）
// ============================================================


/** Local SAF archives only. Stage and verify every entry before publishing any folder. */
@Synchronized
fun installAllFromZipFile(
    zipFile: File,
    destBase: File,
    sourceName: String? = null,
): Result<List<TavernExtensionInfo>> = runCatching {
    require(zipFile.length() in 1..MAX_ARCHIVE_BYTES)
    destBase.mkdirs()
    require(destBase.isDirectory)
    val stage = File(destBase, ".install-" + kotlin.uuid.Uuid.random())
    check(stage.mkdir())
    val moved = mutableListOf<File>()
    try {
        val extensions = ZipFile(zipFile).use { zip ->
            require(zip.size() in 1..4096)
            val entries = zip.entries().asSequence().filterNot { it.isDirectory || it.name.startsWith("__MACOSX/") }.toList()
            require(entries.all { e -> e.name.length in 1..512 && e.name.split('/').all(::isSafeExtensionSegment) })
            require(entries.distinctBy { it.name }.size == entries.size)
            val manifests = entries.filter { it.name.substringAfterLast('/') == "manifest.json" }
            val depth = manifests.minOf { it.name.count { c -> c == '/' } }
            val roots = manifests.filter { it.name.count { c -> c == '/' } == depth }
            require(roots.size in 1..32)
            var remaining = MAX_EXTRACT_BYTES
            roots.map { manifest ->
                val prefix = manifest.name.removeSuffix("manifest.json")
                val folder = requireNotNull(sanitizeFolderName(
                    prefix.removeSuffix("/").substringAfterLast('/').ifBlank { sourceName ?: zipFile.nameWithoutExtension }
                ))
                require(folder.length <= 128 && isSafeExtensionSegment(folder) && !folder.startsWith("."))
                require(!File(destBase, folder).exists()) { "Duplicate extension" }
                val temp = File(stage, folder)
                require(temp.mkdir())
                for (entry in entries.filter { it.name.startsWith(prefix) }) {
                    val file = File(temp, entry.name.removePrefix(prefix)).canonicalFile
                    require(file.path.startsWith(temp.canonicalPath + File.separator))
                    file.parentFile?.mkdirs()
                    val limit = minOf(remaining, if (entry == manifest) 512L * 1024 else 32L * 1024 * 1024)
                    zip.getInputStream(entry).use { input -> file.outputStream().use { copyWithLimit(input, it, limit) } }
                    remaining -= file.length()
                }
                val info = requireNotNull(parseManifest(folder, File(temp, "manifest.json").readText()))
                require(info.js.isNotBlank() && resolveExtensionFile(stage, folder, info.js.removePrefix("./")) != null)
                require(info.css.isBlank() || resolveExtensionFile(stage, folder, info.css.removePrefix("./")) != null)
                info
            }
        }
        for (info in extensions) {
            val dest = File(destBase, info.folder)
            check(!dest.exists() && File(stage, info.folder).renameTo(dest))
            moved += dest
        }
        extensions
    } catch (error: Throwable) {
        moved.forEach { it.deleteRecursively() }
        throw error
    } finally {
        stage.deleteRecursively()
    }
}

fun removeExtension(context: Context, folder: String): Boolean {
    if (!isSafeExtensionSegment(folder) || folder.startsWith(".")) return false
    val base = extensionsBaseDir(context).canonicalFile
    val dir = File(base, folder)
    return dir.canonicalFile == dir && dir.isDirectory && dir.deleteRecursively()
}

fun installFromZipFile(
    zipFile: File,
    destBase: File,
    sourceName: String? = null,
): Result<TavernExtensionInfo> =
    installAllFromZipFile(zipFile, destBase, sourceName).mapCatching { it.first() }

/** 从 SAF Uri 安装单个或多个扩展（应用内导入入口，支持合集包一次性安装全部扩展）。 */
suspend fun installAllFromZipUri(
    context: Context,
    uri: Uri,
    beforePublish: suspend (Set<String>) -> Unit,
): Result<List<TavernExtensionInfo>> =
    withContext(Dispatchers.IO) {
        val base = extensionsBaseDir(context).apply { mkdirs() }
        val stage = File(base, ".pending-" + kotlin.uuid.Uuid.random())
        val tmp = File.createTempFile("stext-", ".zip", context.cacheDir)
        try {
            check(stage.mkdir())
            context.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { out -> copyWithLimit(input, out, MAX_ARCHIVE_BYTES) }
            } ?: error("Unreadable document")
            val name = queryDisplayName(context, uri)?.removeSuffix(".zip")
            val extensions = installAllFromZipFile(tmp, stage, name).getOrThrow()
            val names = extensions.map { it.folder }.toSet()
            require(names.none { File(base, it).exists() })
            beforePublish(names)
            val published = mutableListOf<File>()
            try {
                for (folder in names) {
                    val destination = File(base, folder)
                    check(!destination.exists() && File(stage, folder).renameTo(destination))
                    published += destination
                }
            } catch (error: Throwable) {
                published.forEach { it.deleteRecursively() }
                throw error
            }
            Result.success(extensions)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stage.deleteRecursively()
            tmp.delete()
        }
    }

private fun copyWithLimit(input: InputStream, output: OutputStream, limit: Long) {
    val buf = ByteArray(64 * 1024)
    var total = 0L
    while (true) {
        val n = input.read(buf)
        if (n < 0) break
        total += n
        if (total > limit) error("文件超过 ${limit / 1024 / 1024}MB 上限")
        output.write(buf, 0, n)
    }
}

internal fun queryDisplayName(context: Context, uri: Uri): String? = try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else null
        }
} catch (_: Exception) {
    null
}

