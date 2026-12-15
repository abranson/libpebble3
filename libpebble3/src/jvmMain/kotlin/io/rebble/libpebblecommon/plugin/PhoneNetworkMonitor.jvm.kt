package io.rebble.libpebblecommon.plugin

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** JVM target stub — no phone radios to surface. */
public actual class PhoneNetworkMonitor {
    public actual val cellGeneration: Flow<String?> = flowOf(null)
    public actual val connection: Flow<String?> = flowOf(null)
}
