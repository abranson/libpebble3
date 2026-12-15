package io.rebble.libpebblecommon.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

// Microphone is bit 0. Rename in place so the locker sync rows survive with their parent.
internal val MIGRATION_53_54 = object : Migration(53, 54) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE LockerEntryEntity RENAME COLUMN microphoneGranted TO watchPermissions")
    }
}

// Sailfish v55 shipped Send Text and oxygen before the upstream calendar icon column.
internal val MIGRATION_55_56 = object : Migration(55, 56) {
    override fun migrate(connection: SQLiteConnection) {
        connection.addColumnIfMissing("CalendarEntity", "iconCode", "TEXT DEFAULT null")
        connection.execSQL("ALTER TABLE LockerEntryEntity ADD COLUMN hiddenInLauncher INTEGER NOT NULL DEFAULT 0")
    }
}

// Older Linux databases can already have the Send Text tables and oxygen columns.
internal val MIGRATION_57_58 = object : Migration(57, 58) {
    override fun migrate(connection: SQLiteConnection) {
        // System apps are local. Keep the existing launcher position and messaging routes.
        connection.execSQL("""
            UPDATE LockerEntryEntity SET title = 'Chat'
            WHERE systemApp = 1 AND id = '0863fc6a-66c5-4f62-ab8a-82ed00a98b5d'
              AND title = 'SendText'
        """.trimIndent())
        connection.addColumnIfMissing("health_data", "spo2Percent", "INTEGER NOT NULL DEFAULT 0")
        connection.addColumnIfMissing("health_data", "spo2Quality", "INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("""
            CREATE TABLE IF NOT EXISTS `SendTextContactEntity` (
                `recordHashcode` INTEGER NOT NULL,
                `deleted` INTEGER NOT NULL,
                `sync` INTEGER NOT NULL DEFAULT 1,
                `contactId` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `methodsJson` TEXT NOT NULL,
                PRIMARY KEY(`contactId`)
            )
        """.trimIndent())
        connection.execSQL("""
            CREATE TABLE IF NOT EXISTS `SendTextContactSyncEntity` (
                `recordId` TEXT NOT NULL,
                `transport` TEXT NOT NULL,
                `watchSynchHashcode` INTEGER NOT NULL,
                PRIMARY KEY(`recordId`, `transport`),
                FOREIGN KEY(`recordId`)
                    REFERENCES `SendTextContactEntity`(`contactId`)
                    ON UPDATE CASCADE ON DELETE CASCADE
            )
        """.trimIndent())
        connection.execSQL("""
            CREATE TABLE IF NOT EXISTS `SendTextCannedResponsesEntity` (
                `recordHashcode` INTEGER NOT NULL,
                `deleted` INTEGER NOT NULL,
                `sync` INTEGER NOT NULL DEFAULT 1,
                `source` TEXT NOT NULL,
                `responsesJson` TEXT NOT NULL,
                PRIMARY KEY(`source`)
            )
        """.trimIndent())
        connection.execSQL("""
            CREATE TABLE IF NOT EXISTS `SendTextCannedResponsesSyncEntity` (
                `recordId` TEXT NOT NULL,
                `transport` TEXT NOT NULL,
                `watchSynchHashcode` INTEGER NOT NULL,
                PRIMARY KEY(`recordId`, `transport`),
                FOREIGN KEY(`recordId`)
                    REFERENCES `SendTextCannedResponsesEntity`(`source`)
                    ON UPDATE CASCADE ON DELETE CASCADE
            )
        """.trimIndent())
    }
}

internal fun SQLiteConnection.addColumnIfMissing(table: String, column: String, type: String) {
    val present = prepare("PRAGMA table_info(`$table`)").use { statement ->
        while (statement.step()) {
            if (statement.getText(1) == column) return@use true
        }
        false
    }
    if (!present) execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $type")
}
