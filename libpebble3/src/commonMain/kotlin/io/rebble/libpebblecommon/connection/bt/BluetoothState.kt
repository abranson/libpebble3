package io.rebble.libpebblecommon.connection.bt

import io.rebble.libpebblecommon.connection.AppContext
import io.rebble.libpebblecommon.di.LibPebbleCoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal interface BluetoothStateProvider {
    fun init()
    val state: StateFlow<BluetoothState>
    // On Android <12 this is false when location services are off, even if `state` is Enabled.
    fun scanningAvailable(): Boolean
}

public enum class BluetoothState {
    Enabled,
    Disabled,
    ;

    public fun enabled(): Boolean = this == Enabled
}

internal expect fun nativeBluetoothStateFlow(appContext: AppContext): Flow<BluetoothState>

internal expect fun locationServicesBlockScanning(appContext: AppContext): Boolean

/**
 * Whether BLE scanning prerequisites are met. Backed by Kable's availability API on
 * android/ios (covers e.g. Android <12 location-services requirement); adapter power
 * state on jvm/Linux.
 */
internal expect fun bluetoothAvailabilityFlow(appContext: AppContext): Flow<Boolean>

internal class RealBluetoothStateProvider(
    private val libPebbleCoroutineScope: LibPebbleCoroutineScope,
    private val appContext: AppContext,
) : BluetoothStateProvider {
    private val _state = MutableStateFlow(BluetoothState.Disabled)
    override val state: StateFlow<BluetoothState> = _state.asStateFlow()

    override fun scanningAvailable(): Boolean = !locationServicesBlockScanning(appContext)

    override fun init() {
        libPebbleCoroutineScope.launch {
            bluetoothAvailabilityFlow(appContext).collect { available ->
                _scanningAvailable.value = available
                if (nativeFlow == null) {
                    _state.value = if (available) BluetoothState.Enabled else BluetoothState.Disabled
                }
            }
        }
        if (nativeFlow != null) {
            libPebbleCoroutineScope.launch {
                nativeFlow.collect { _state.value = it }
            }
        }
    }
}
