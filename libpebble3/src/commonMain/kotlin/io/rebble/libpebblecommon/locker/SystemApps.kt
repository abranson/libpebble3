package io.rebble.libpebblecommon.locker

import io.rebble.libpebblecommon.messaging.usesSendTextRoutes
import io.rebble.libpebblecommon.SystemAppIDs
import io.rebble.libpebblecommon.metadata.WatchType
import kotlin.uuid.Uuid

public enum class SystemApps(
    public val uuid: Uuid,
    public val displayName: String,
    public val type: AppType,
    public val compatiblePlatforms: List<WatchType>,
    public val defaultOrder: Int,
) {
    // Apps
    Settings(SystemAppIDs.SETTINGS_APP_UUID, "Settings", AppType.Watchapp, WatchType.entries, defaultOrder = -10),
    Music(SystemAppIDs.MUSIC_APP_UUID, "Music", AppType.Watchapp, WatchType.entries, defaultOrder = -9),
    Notifications(SystemAppIDs.NOTIFICATIONS_APP_UUID, "Notifications", AppType.Watchapp, WatchType.entries, defaultOrder = -8),
    Alarms(SystemAppIDs.ALARMS_APP_UUID, "Alarms", AppType.Watchapp, WatchType.entries, defaultOrder = if (usesSendTextRoutes) -6 else -7),
    Weather(SystemAppIDs.WEATHER_APP_UUID, "Weather", AppType.Watchapp, ALL_EXCEPT_APLITE, defaultOrder = if (usesSendTextRoutes) -5 else -6),
    Health(SystemAppIDs.HEALTH_APP_UUID, "Health", AppType.Watchapp, ALL_EXCEPT_APLITE, defaultOrder = if (usesSendTextRoutes) -4 else -5),
    Chat(
        SystemAppIDs.SMS_APP_UUID,
        if (usesSendTextRoutes) "Send Text" else "Chat",
        AppType.Watchapp,
        if (usesSendTextRoutes) ALL_EXCEPT_APLITE else WatchType.entries,
        defaultOrder = if (usesSendTextRoutes) -7 else -4,
    ),
    Workout(SystemAppIDs.WORKOUT_APP_UUID, "Workout", AppType.Watchapp, ALL_EXCEPT_APLITE, defaultOrder = -3),
    Watchfaces(SystemAppIDs.WATCHFACES_APP_UUID, "Watchfaces", AppType.Watchapp, WatchType.entries, defaultOrder = -2),
    Timeline(SystemAppIDs.TIMELINE_MENU_ENTRY_UUID, "Timeline", AppType.Watchapp, WatchType.entries, defaultOrder = 100),
    // Faces
    Tictoc(SystemAppIDs.TICTOC_APP_UUID, "Tictoc", AppType.Watchface, WatchType.entries, defaultOrder = -2),
    Kickstart(SystemAppIDs.KICKSTART_APP_UUID, "Kickstart", AppType.Watchface, ALL_EXCEPT_APLITE, defaultOrder = -1),
}

private val ALL_EXCEPT_APLITE = WatchType.entries.filter {
    it != WatchType.APLITE
}
