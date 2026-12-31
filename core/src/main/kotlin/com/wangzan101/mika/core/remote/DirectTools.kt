package com.wangzan101.mika.core.remote

import com.wangzan101.mika.core.cap.phone.PhoneGroup
import com.wangzan101.mika.core.tool.Risk
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Arif Mika Direct Control (fork addition): an external agent (Muse) drives the phone
 * directly through MCP, with no internal model in the loop. The internal phone tools are
 * bridged with their original names, descriptions and JSON Schemas, and executed through
 * the same dispatcher/executor a Mika task uses, so safety gates, pacing and the
 * forbidden-apps list still apply.
 *
 * Only the phase-2 allowlist below is exposed. Brain-role tools (spawn_agent, ask_user,
 * hand_to_user, end_not_done, do_each), vision-model tools (phone_describe,
 * phone_find_visually), file-sharing tools and root_run_command are deliberately absent.
 */

/** One direct tool result: structured JSON plus an optional PNG screenshot. */
class DirectResult(val structured: JsonObject, val imagePng: ByteArray? = null)

/**
 * The app-side direct session. Implemented in the app module, where the virtual display,
 * shell helper and settings live. All methods must be safe to call when no session is
 * open; [callTool] auto-opens a session so a client can start with any phone tool.
 */
interface DirectPort {
    /** The user-facing Direct Control switch. When off, no direct tools are listed. */
    val enabled: Boolean

    /** Open (or reuse) the direct session: seat + background display + dispatcher. */
    suspend fun open(): JsonObject

    /** Close the session and release the seat/display. Safe when already closed. */
    suspend fun close(): JsonObject

    /** Session state without side effects. */
    fun status(): JsonObject

    /** Run one allowlisted internal phone tool by name with JSON arguments. */
    suspend fun callTool(name: String, args: JsonObject): DirectResult
}

class DirectTools(private val port: DirectPort) {

    val tools: List<RemoteTool> = sessionTools + bridgedTools

    fun has(name: String) = tools.any { it.name == name }

    /** Full result including a screenshot image, for the MCP endpoint. */
    suspend fun callDirect(name: String, args: JsonObject): DirectResult = when (name) {
        OPEN -> DirectResult(port.open())
        CLOSE -> DirectResult(port.close())
        STATUS -> DirectResult(port.status())
        in ALLOWLIST -> port.callTool(name, args)
        else -> throw RemoteToolError("Unknown tool: $name")
    }

    /** Structured-only result, for the HTTP API sharing [PhoneTools]. */
    suspend fun call(name: String, args: JsonObject): JsonObject = callDirect(name, args).structured

    companion object {
        const val OPEN = "direct_open"
        const val CLOSE = "direct_close"
        const val STATUS = "direct_status"

        /** Phase-2 allowlist: core phone control on the background display. */
        val ALLOWLIST: Set<String> = setOf(
            // Read the background screen (structured elements with refs, screenshot)
            "phone_observe", "phone_list_elements", "phone_screenshot", "phone_diagnose",
            "phone_query", "phone_find", "phone_extract", "phone_collect",
            "phone_wait", "phone_event", "phone_dialog",
            // Act on it
            "phone_tap", "phone_scroll", "phone_swipe", "phone_type_text", "phone_clear_text",
            "phone_back", "phone_press_key", "phone_gesture", "phone_run", "phone_set_wheel",
            "phone_system_command",
            // Apps and links
            "phone_list_apps", "phone_launch_app", "phone_take_user_app",
            "phone_present_to_user", "phone_app_after_task",
            "phone_open_link", "phone_share_text",
        )

        private val emptySchema = buildJsonObject {
            put("type", "object"); put("properties", JsonObject(emptyMap()))
            put("required", buildJsonArray {}); put("additionalProperties", false)
        }

        private val sessionTools = listOf(
            RemoteTool(
                OPEN,
                "Open a Direct Control session on the phone's background display and take the phone seat. " +
                    "Call this before phone_* tools; the user's main screen stays free. Fails while a Mika agent " +
                    "task is using the phone display. The session closes itself after a few idle minutes.",
                emptySchema, false,
            ),
            RemoteTool(
                CLOSE,
                "Close the Direct Control session and release the background display and phone seat.",
                emptySchema, false,
            ),
            RemoteTool(
                STATUS,
                "Report whether Direct Control is enabled on the phone and whether a session is open.",
                emptySchema, true,
            ),
        )

        /**
         * The allowlisted internal tools with their original definitions. Generated from
         * the registry so names/descriptions/schemas can never drift from the internal ones.
         */
        private val bridgedTools: List<RemoteTool> by lazy {
            val json = Json { ignoreUnknownKeys = true }
            PhoneGroup.tools.filter { it.name in ALLOWLIST }.map { tool ->
                val schema = runCatching {
                    json.parseToJsonElement(tool.def.spec().parametersJsonSchema) as JsonObject
                }.getOrElse { emptySchema }
                RemoteTool(tool.name, tool.description, schema, tool.risk == Risk.Read)
            }
        }
    }
}
