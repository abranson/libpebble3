package io.rebble.libpebblecommon.locker

import io.rebble.libpebblecommon.messaging.usesSendTextRoutes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SystemAppOrderTest {
    private val allButChat = SystemApps.entries.filter { it != SystemApps.Chat }.map { it.uuid }

    private val next = if (usesSendTextRoutes) SystemApps.Alarms else SystemApps.Workout

    @Test
    fun chatFollowsPlatformOrder() {
        assertEquals(next, SystemApps.Chat.nextInstalled(allButChat))
    }

    @Test
    fun skipsAppsThatAreNotInstalled() {
        val withoutNext = allButChat.filter { it != next.uuid }
        val afterNext = if (usesSendTextRoutes) SystemApps.Weather else SystemApps.Watchfaces
        assertEquals(afterNext, SystemApps.Chat.nextInstalled(withoutNext))
    }

    @Test
    fun onlyLooksAtTheSameType() {
        assertNull(SystemApps.Kickstart.nextInstalled(allButChat))
    }
}
