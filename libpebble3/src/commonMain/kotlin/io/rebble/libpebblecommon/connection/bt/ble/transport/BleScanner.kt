package io.rebble.libpebblecommon.connection.bt.ble.transport

import io.rebble.libpebblecommon.BleConfigFlow
import io.rebble.libpebblecommon.connection.BleScanResult
import kotlinx.coroutines.flow.Flow

internal expect fun libpebbleBleScanner(bleConfigFlow: BleConfigFlow): BleScanner

internal fun bleScanner(bleConfigFlow: BleConfigFlow): BleScanner = libpebbleBleScanner(bleConfigFlow)

internal interface BleScanner {
    fun scan(): Flow<BleScanResult>
}
