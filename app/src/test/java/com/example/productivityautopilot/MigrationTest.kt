package com.example.productivityautopilot

import com.example.productivityautopilot.data.database.ProductivityDatabase
import org.junit.Assert.assertNotNull
import org.junit.Test

class MigrationTest {

    @Test
    fun verifyMigrationsDefined() {
        assertNotNull(ProductivityDatabase.MIGRATION_1_2)
        assertNotNull(ProductivityDatabase.MIGRATION_2_3)
        assertNotNull(ProductivityDatabase.MIGRATION_3_4)
        assertNotNull(ProductivityDatabase.MIGRATION_4_5)
    }
}
