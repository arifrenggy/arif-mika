package com.wangzan101.mika.chat.ui

import kotlinx.coroutines.flow.StateFlow

/**
 * Renggy Flex Direct Chat (fork addition): when no model provider is configured but
 * Direct Control is on, chat messages go to the Direct inbox for the external agent
 * (Muse) instead of being blocked with "no model". The reply arrives over MCP
 * (direct_reply) and is written back into the conversation turn.
 */
class DirectChatDeps(
    val enabled: StateFlow<Boolean>,
    /** Queue one chat message. [runId] is the conversation turn id ("direct:<uuid>"). */
    val enqueue: (conversationId: String, runId: String, text: String) -> Unit,
) {
    companion object {
        const val RUN_PREFIX = "direct:"
    }
}
