package com.wangzan101.mika.settings

import com.wangzan101.mika.core.workspace.AtomicFiles
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.File

/**
 * Arif Mika Direct Control 的开关:开着时,连进来的外部 agent(Muse)能经 MCP 直接
 * 操作手机后台屏(direct_* / phone_* 工具),不经 Mika 内部模型。默认关着;
 * 存成一个小 JSON 文件,和 [McpSettings] 同一套写法。
 */
class DirectControlSettings(private val dir: File) {
    private val file = File(dir, "direct-control.json")
    private val _enabled: MutableStateFlow<Boolean>

    init {
        val o = runCatching { Json.parseToJsonElement(file.readText()) as? JsonObject }.getOrNull()
        _enabled = MutableStateFlow((o?.get("enabled") as? JsonPrimitive)?.booleanOrNull ?: false)
    }

    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    @Synchronized fun setEnabled(on: Boolean) {
        if (_enabled.value == on) return
        _enabled.value = on
        dir.mkdirs()
        AtomicFiles.write(file, buildJsonObject { put("enabled", on) }.toString(), durable = false)
    }
}
