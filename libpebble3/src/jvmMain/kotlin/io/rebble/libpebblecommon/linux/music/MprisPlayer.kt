package io.rebble.libpebblecommon.linux.music

import org.freedesktop.dbus.annotations.DBusInterfaceName
import org.freedesktop.dbus.interfaces.DBusInterface
import org.freedesktop.dbus.messages.DBusSignal

/**
 * MPRIS2 player controls (dynamic proxy). Properties are read through
 * [org.freedesktop.dbus.interfaces.Properties] instead of being declared here.
 */
@Suppress("FunctionName")
@DBusInterfaceName("org.mpris.MediaPlayer2.Player")
public interface MprisPlayer : DBusInterface {
    public fun Play()
    public fun Pause()
    public fun PlayPause()
    public fun Next()
    public fun Previous()

    /** Emitted when playback position jumps; [position] is in microseconds. */
    public class Seeked(path: String, public val position: Long) : DBusSignal(path, position)
}
