package io.rebble.libpebblecommon.chat

import kotlinx.coroutines.flow.MutableStateFlow

// Linux uses SendTextManager and its configured account routes instead of number-only Chat.
internal actual fun chatSupported(): Boolean = false

internal object JvmChatPlatform : ChatPlatform {
    override val availability = MutableStateFlow(ChatAvailability.Unsupported)
    override suspend fun send(number: String, text: String): Boolean = false
}
