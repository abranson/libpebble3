package io.rebble.libpebblecommon.connection.bt.ble.transport

import io.rebble.libpebblecommon.connection.PebbleBleIdentifier
import io.rebble.libpebblecommon.connection.PlatformIdentifier
import io.rebble.libpebblecommon.connection.bt.ble.BlePlatformConfig
import io.rebble.libpebblecommon.connection.bt.ble.transport.impl.KableGattConnector
import io.rebble.libpebblecommon.connection.bt.ble.transport.impl.kableBleScanner
import io.rebble.libpebblecommon.di.ConnectionCoroutineScope

internal actual fun libpebbleBleScanner(bleConfigFlow: io.rebble.libpebblecommon.BleConfigFlow): BleScanner = kableBleScanner(bleConfigFlow)

internal actual fun libpebbleGattConnector(
    identifier: PebbleBleIdentifier,
    platformIdentifier: PlatformIdentifier,
    scope: ConnectionCoroutineScope,
    blePlatformConfig: BlePlatformConfig,
): GattConnector = KableGattConnector(
    identifier = identifier,
    platformIdentifier = platformIdentifier as PlatformIdentifier.BlePlatformIdentifier,
    scope = scope,
    blePlatformConfig = blePlatformConfig,
)
