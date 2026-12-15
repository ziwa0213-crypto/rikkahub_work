package me.rerere.rikkahub.data.ai.tools

import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import me.rerere.ai.core.InputSchema
import me.rerere.ai.core.MessageRole
import me.rerere.ai.core.Tool
import me.rerere.ai.ui.UIMessage
import me.rerere.ai.ui.UIMessagePart
import me.rerere.rikkahub.data.db.fts.MessageSearchResult
import me.rerere.rikkahub.data.db.fts.MessageSearchSort
import me.rerere.rikkahub.data.ai.ContextBudget
import me.rerere.rikkahub.data.ai.BackgroundContextBudgetExceeded
import me.rerere.rikkahub.data.ai.BackgroundRequestBudget
import me.rerere.rikkahub.data.model.Conversation
import me.rerere.rikkahub.data.repository.ConversationRepository
import me.rerere.rikkahub.utils.JsonInstantPretty
import me.rerere.rikkahub.utils.toLocalDate
import kotlin.uuid.Uuid

/**
 * Tools that let the assistant query the user's past conversations on demand, instead of
 * statically injecting recent chats into the system prompt (which would break prompt caching).
 */
fun createConversationTools(
    conversationRepo: ConversationRepository,
    assistantId: Uuid?,
    pulse: Boolean = false,
): List<Tool> = listOf(
    Tool(
        name = "recent_chats",
        description = """
            List the user's recent conversations with you to understand their preferences and ongoing topics.
            Returns conversation titles and the date of last activity, ordered by pinned first then most recently updated.
            Use this when you need quick context about what the user has been discussing lately.
            Only titles and dates are returned; use `conversation_search` to look up the actual content.
        """.trimIndent(),
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("limit", buildJsonObject {
                        put("type", "integer")
                        put(
                            "description",
                            "Maximum number of recent conversations to return (default: 10, max: 30)"
                        )
                    })
                }
            )
        },
        execute = {
            val limit = (it.jsonObject["limit"]?.jsonPrimitive?.intOrNull ?: 10).coerceIn(1, 30)
            val recent = if (pulse) {
                conversationRepo.getRecentPulseSummaries(limit)
            } else {
                conversationRepo.getRecentConversations(
                    assistantId = assistantId,
                    limit = limit,
                )
            }
            val payload = buildJsonArray {
                recent.forEach { conversation ->
                    add(buildJsonObject {
                        put("id", conversation.id.toString())
                        put("title", conversation.title.ifBlank { "Untitled" })
                        put("last_chat", conversation.updateAt.toLocalDate())
                    })
                }
            }
            listOf(UIMessagePart.Text(JsonInstantPretty.encodeToString(payload)))
        }
    ),
    // 和 recent_chats 一样只查当前助手的对话，否则会搜到其他助手的私人聊天 (#2372)
    conversationSearchTool { query ->
        conversationRepo.searchMessages(query, MessageSearchSort.RELEVANCE, assistantId)
    },
)

private fun conversationSearchTool(search: suspend (query: String) -> List<MessageSearchResult>) = Tool(
    name = "conversation_search",
    description = """
        Full-text search across the user's past conversations to recall specific information they mentioned before.
        Use focused keywords. Run multiple searches with different keywords if needed.
        Each result includes the conversation title, a snippet with matched keywords wrapped in [brackets], and the date.
    """.trimIndent(),
    parameters = {
        InputSchema.Obj(
            properties = buildJsonObject {
                put("query", buildJsonObject {
                    put("type", "string")
                    put("description", "Keywords to search for in past conversation messages")
                })
                put("limit", buildJsonObject {
                    put("type", "integer")
                    put(
                        "description",
                        "Maximum number of results to return (default: 15, max: 50)"
                    )
                })
            },
            required = listOf("query")
        )
    },
    execute = {
        val query = it.jsonObject["query"]?.jsonPrimitive?.contentOrNull
            ?: error("query is required")
        val limit = (it.jsonObject["limit"]?.jsonPrimitive?.intOrNull ?: 15).coerceIn(1, 50)
        val results = search(query).take(limit)
        val payload = buildJsonArray {
            results.forEach { result ->
                add(buildJsonObject {
                    put("conversation_id", result.conversationId)
                    put("title", result.title.ifBlank { "Untitled" })
                    put("snippet", result.snippet)
                    put("date", result.updateAt.toLocalDate())
                })
            }
        }
        listOf(UIMessagePart.Text(JsonInstantPretty.encodeToString(payload)))
    }
)

private const val READ_DEFAULT_LIMIT = 20
private const val READ_MAX_LIMIT = 40
private const val READ_MESSAGE_LENGTH = 12_000

/**
 * 给后台记忆整理用的对话查询工具，只能看到 [assistantIds] 这些助手的对话：
 * 独立记忆库的助手不该读到别的助手的对话内容。
 */
internal fun createMemoryConversationTools(
    conversationRepo: ConversationRepository,
    assistantIds: Set<Uuid>,
    allowedConversationIds: Set<Uuid>? = null,
    segmentedRead: Boolean = true,
    readTokenBudget: () -> Int = { Int.MAX_VALUE },
    onReadBudgetExceeded: (BackgroundContextBudgetExceeded) -> Unit = {},
): List<Tool> = listOf(
    conversationSearchTool { query -> conversationRepo.searchMessagesOfAssistants(query, assistantIds)
        .filter { allowedConversationIds == null || it.conversationId in allowedConversationIds.map(Uuid::toString) } },
    Tool(
        name = "conversation_read",
        description = """
            Read the messages of one conversation in full, by position.
            Use it when a message you were given was cut off, or a search snippet needs its surrounding context.
            Positions are the #numbers shown next to each message.
        """.trimIndent(),
        parameters = {
            InputSchema.Obj(
                properties = buildJsonObject {
                    put("conversation_id", buildJsonObject {
                        put("type", "string")
                        put("description", "Id of the conversation")
                    })
                    put("offset", buildJsonObject {
                        put("type", "integer")
                        put("description", "Position of the first message to return (default: 0)")
                    })
                    put("limit", buildJsonObject {
                        put("type", "integer")
                        put(
                            "description",
                            "Maximum number of messages to return (default: $READ_DEFAULT_LIMIT, max: $READ_MAX_LIMIT)"
                        )
                    })
                    if (segmentedRead) {
                        put("char_offset", buildJsonObject {
                            put("type", "integer")
                            put("description", "Unicode character offset within each message (default: 0). Keep offset at the returned message position when continuing.")
                        })
                        put("char_limit", buildJsonObject {
                            put("type", "integer")
                            put("description", "Maximum Unicode characters per message (default: 4000, max: 12000). Output may be reduced to fit the remaining context budget.")
                        })
                    }
                },
                required = listOf("conversation_id")
            )
        },
        execute = {
            val args = it.jsonObject
            val conversation = args["conversation_id"]?.jsonPrimitive?.contentOrNull
                ?.let { id -> runCatching { Uuid.parse(id) }.getOrNull() }
                ?.let { id -> conversationRepo.getConversationById(id) }
                ?.takeIf { conversation -> isMemoryConversationAllowed(conversation, assistantIds, allowedConversationIds) }
                ?: error("conversation not found")
            val offset = (args["offset"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
            val limit = (args["limit"]?.jsonPrimitive?.intOrNull ?: READ_DEFAULT_LIMIT).coerceIn(1, READ_MAX_LIMIT)
            val messages = conversation.dialogueMessages()
            if (segmentedRead) {
                val payload = try { memoryReadPage(conversation,
                    offset, limit,
                    (args["char_offset"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0),
                    (args["char_limit"]?.jsonPrimitive?.intOrNull ?: 4000).coerceIn(1, READ_MESSAGE_LENGTH),
                    readTokenBudget())
                } catch (e: BackgroundContextBudgetExceeded) {
                    onReadBudgetExceeded(e)
                    throw e
                }
                return@Tool listOf(UIMessagePart.Text(payload.toString()))
            }
            val payload = buildJsonObject {
                put("title", conversation.title.ifBlank { "Untitled" })
                put("total", messages.size)
                put("messages", buildJsonArray {
                    messages.drop(offset).take(limit).forEachIndexed { index, message ->
                        add(buildJsonObject {
                            put("position", offset + index)
                            put("role", message.role.name)
                            put("date", message.createdAt.date.toString())
                            put("text", message.toText().take(READ_MESSAGE_LENGTH))
                        })
                    }
                })
            }
            listOf(UIMessagePart.Text(payload.toString()))
        }
    ),
)

/** 当前分支上用户和助手的消息，位置编号以这个列表为准 */
internal fun Conversation.dialogueMessages(): List<UIMessage> =
    currentMessages.filter { it.role == MessageRole.USER || it.role == MessageRole.ASSISTANT }

internal fun isMemoryConversationAllowed(conversation: Conversation, assistantIds: Set<Uuid>, allowedConversationIds: Set<Uuid>?): Boolean =
    conversation.assistantId in assistantIds && (allowedConversationIds == null || conversation.id in allowedConversationIds)

/** The offsets are Unicode code points, matching the organizer's transcript truncation. */
internal fun memoryReadPage(
    conversation: Conversation,
    offset: Int,
    limit: Int,
    charOffset: Int,
    charLimit: Int,
    tokenBudget: Int,
): JsonObject {
    val messages = conversation.dialogueMessages()
    val result = mutableListOf<JsonObject>()
    var nextPosition: Int? = null
    fun payload(extra: JsonObject? = null) = buildJsonObject {
        put("title", conversation.title.ifBlank { "Untitled" })
        put("total", messages.size)
        put("messages", buildJsonArray { result.forEach(::add); extra?.let(::add) })
        put("next_offset", nextPosition?.let { kotlinx.serialization.json.JsonPrimitive(it) } ?: JsonNull)
    }
    fun tokens(value: JsonObject): Int = ContextBudget.estimateTokens(listOf(UIMessage.user(value.toString())))
    fun fits(value: JsonObject): Boolean = tokens(value).toLong() + 32 <= tokenBudget
    fun exhausted(value: JsonObject): Nothing = throw BackgroundContextBudgetExceeded(
        BackgroundRequestBudget(limit = tokenBudget, reserve = 32, inputTokens = tokens(value)))
    for (position in offset until minOf(messages.size.toLong(), offset.toLong() + limit).toInt()) {
        val message = messages[position]
        val text = message.toText()
        val total = text.codePointCount(0, text.length)
        // char_offset continues the selected message only. Subsequent messages start at zero;
        // applying the same offset to them would silently drop their leading content.
        val start = if (position == offset) charOffset.coerceIn(0, total) else 0
        fun piece(count: Int) = buildJsonObject {
            val end = start + count
            put("position", position)
            put("role", message.role.name)
            put("date", message.createdAt.date.toString())
            put("text", text.substring(text.offsetByCodePoints(0, start), text.offsetByCodePoints(0, end)))
            put("truncated", end < total)
            put("next_char_offset", if (end < total) kotlinx.serialization.json.JsonPrimitive(end) else JsonNull)
            if (end < total) put("continuation",
                "[truncated at $end characters; continue with conversation_read conversation_id=${conversation.id} offset=$position char_offset=$end]")
        }
        var low = 0
        var high = minOf(charLimit, total - start)
        nextPosition = position
        while (low < high) {
            val mid = low + (high - low + 1) / 2
            if (fits(payload(piece(mid)))) low = mid else high = mid - 1
        }
        if (!fits(payload(piece(low))) || (low == 0 && start < total)) {
            if (result.isEmpty()) exhausted(payload(piece(if (start < total) 1 else 0)))
            break
        }
        result += piece(low)
        nextPosition = if (start + low < total) position else (position + 1).takeIf { it < messages.size }
        if (start + low < total) break
    }
    return payload().also { if (!fits(it)) exhausted(it) }
}
