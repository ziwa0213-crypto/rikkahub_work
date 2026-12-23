package me.rerere.rikkahub.data.ai.tools

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.rerere.ai.core.Tool
import me.rerere.rikkahub.data.model.ToolApprovalMode

enum class ToolTier {
    L0_READ,
    L1_SELF,
    L2_CREATE,
    L3_SELF,
    L3_REWRITE,
}

private const val MCP_PREFIX = "mcp__"
private val DEFAULT_TIER = ToolTier.L3_REWRITE

// HITL tools must be intercepted by the approval flow because their execute path is not callable directly.
private val HITL_TOOLS = setOf("ask_user")

// External SMS sending is always an explicit human decision, including AllowAll.
private val ALWAYS_CONFIRM_TOOLS = setOf("send_sms")

private val TIERS: Map<String, (JsonElement) -> ToolTier> = mapOf(
    "mingli" to { _ -> ToolTier.L0_READ },
    "mingli_guide" to { _ -> ToolTier.L0_READ },
    "shizuku_force_stop" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_kill_all" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_settings_put" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_install_apk" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_uninstall_apk" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_screen_record" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_wifi" to { _ -> ToolTier.L3_REWRITE },
    "shizuku_dumpsys" to { _ -> ToolTier.L0_READ },
    "read_notifications" to { _ -> ToolTier.L0_READ },
    "read_sms" to { _ -> ToolTier.L0_READ },
    "send_sms" to { _ -> ToolTier.L3_REWRITE },
    "calendar_query" to { _ -> ToolTier.L0_READ },
    "chart_display" to { _ -> ToolTier.L0_READ },
    "get_time_info" to { _ -> ToolTier.L0_READ },
    "get_screen_time" to { _ -> ToolTier.L0_READ },
    "recent_chats" to { _ -> ToolTier.L0_READ },
    "conversation_search" to { _ -> ToolTier.L0_READ },
    "search_web" to { _ -> ToolTier.L0_READ },
    "scrape_web" to { _ -> ToolTier.L0_READ },
    "use_skill" to { _ -> ToolTier.L0_READ },
    "text_to_speech" to { _ -> ToolTier.L1_SELF },
    "ask_user" to { _ -> ToolTier.L1_SELF },
    "calendar_create" to { _ -> ToolTier.L2_CREATE },
    "set_alarm" to { _ -> ToolTier.L2_CREATE },
    "character_style_note" to { _ -> ToolTier.L2_CREATE },
    "presence_now" to { _ -> ToolTier.L0_READ },
    "presence_notifications" to { _ -> ToolTier.L0_READ },
    "presence_media" to { _ -> ToolTier.L0_READ },
    "presence_screen" to { _ -> ToolTier.L0_READ },
    "presence_screenshot" to { _ -> ToolTier.L0_READ },
    "calendar_delete" to { _ -> ToolTier.L3_REWRITE },
    "eval_javascript" to { _ -> ToolTier.L3_REWRITE },
    "workspace_read_file" to { _ -> ToolTier.L1_SELF },
    "workspace_write_file" to { _ -> ToolTier.L3_REWRITE },
    "workspace_edit_file" to { _ -> ToolTier.L3_REWRITE },
    "workspace_shell" to { _ -> ToolTier.L3_REWRITE },
    "workspace_shell_output" to { _ -> ToolTier.L3_SELF },
    "workspace_shell_kill" to { _ -> ToolTier.L3_REWRITE },
    "clipboard_tool" to { args ->
        if (args.jsonObject["action"]?.jsonPrimitive?.contentOrNull == "read") {
            ToolTier.L0_READ
        } else {
            ToolTier.L3_REWRITE
        }
    },
    "memory_tool" to { args ->
        when (args.jsonObject["action"]?.jsonPrimitive?.contentOrNull) {
            "create" -> ToolTier.L2_CREATE
            "edit", "delete" -> ToolTier.L3_REWRITE
            else -> ToolTier.L3_REWRITE
        }
    },
    "browser_read" to { _ -> ToolTier.L0_READ },
    "browser_state" to { _ -> ToolTier.L0_READ },
    "browser_list_actions" to { _ -> ToolTier.L0_READ },
    "browser_done" to { _ -> ToolTier.L0_READ },
    "browser_scroll" to { _ -> ToolTier.L1_SELF },
    "browser_open" to { _ -> ToolTier.L3_REWRITE },
    "browser_click" to { _ -> ToolTier.L3_REWRITE },
    "browser_type" to { _ -> ToolTier.L3_REWRITE },
)

fun tierOf(toolName: String, args: JsonElement): ToolTier = when {
    (toolName.startsWith("plugin_") || toolName.startsWith("tavern_")) -> ToolTier.L3_REWRITE
    toolName.startsWith(MCP_PREFIX) -> ToolTier.L3_REWRITE
    else -> TIERS[toolName]?.invoke(args) ?: DEFAULT_TIER
}

fun requiresApprovalInPartial(toolName: String, args: JsonElement): Boolean =
    tierOf(toolName, args) >= ToolTier.L3_REWRITE

fun applyApprovalMode(tools: List<Tool>, mode: ToolApprovalMode): List<Tool> =
    tools.map { tool ->
        tool.copy(
            needsApproval = { args ->
                if (tool.name in HITL_TOOLS || tool.name in ALWAYS_CONFIRM_TOOLS) {
                    true
                } else {
                    when (mode) {
                        ToolApprovalMode.AskAll -> true
                        ToolApprovalMode.Partial ->
                            tool.needsApproval(args) || requiresApprovalInPartial(tool.name, args)

                        ToolApprovalMode.AllowAll -> false
                    }
                }
            }
        )
    }
