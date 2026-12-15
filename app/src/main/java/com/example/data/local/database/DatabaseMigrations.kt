package com.example.data.local.database

import androidx.room.migration.Migration

/**
 * Registry of explicit, non-destructive Room schema migrations.
 * Never use fallbackToDestructiveMigration in production.
 * Future schema versions (2, 3, ...) must register explicit Migration(from, to) instances here.
 */
object DatabaseMigrations {
    val ALL_MIGRATIONS: Array<Migration> = emptyArray()
}
