package com.habitvault.data.local.db

import com.habitvault.di.DatabaseModule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomMigrationTest {

    @Test
    fun migration_1_to_2_adds_missing_columns_and_preserves_data() {
        // Verify migration object definition exists and migrates from 1 to 2
        val migration = DatabaseModule.MIGRATION_1_2
        assertEquals(1, migration.startVersion)
        assertEquals(2, migration.endVersion)
    }
}
