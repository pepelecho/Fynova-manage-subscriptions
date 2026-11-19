package com.trama.fynova.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trama.fynova.data.local.FynovaDatabase
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** La actualización de la base de datos no puede perder datos del usuario. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FynovaDatabase::class.java)

    @Test fun migrationFrom1To2KeepsAllDataAndAddsCatalogKeys() {
        helper.createDatabase("migration-test", 1).apply {
            execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (1, 'Entretenimiento', 100, 1)")
            execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (2, 'Productividad', 200, 1)")
            execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (3, 'Hogar', 300, 1)")
            execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (4, 'Gimnasio', 400, 0)")
            execSQL("INSERT INTO payment_methods (id, name) VALUES (1, 'PayPal')")
            execSQL("INSERT INTO payment_methods (id, name) VALUES (2, 'Tarjeta')")
            execSQL("INSERT INTO payment_methods (id, name) VALUES (3, 'Transferencia')")
            execSQL("INSERT INTO payment_methods (id, name) VALUES (4, 'Efectivo')")
            close()
        }

        val db = helper.runMigrationsAndValidate("migration-test", 2, true, FynovaDatabase.MIGRATION_1_2)

        fun keys(table: String): Map<Long, String?> = db.query("SELECT id, catalog_key FROM $table ORDER BY id").use { c ->
            buildMap { while (c.moveToNext()) put(c.getLong(0), if (c.isNull(1)) null else c.getString(1)) }
        }
        assertEquals(mapOf(1L to "entertainment", 2L to "productivity", 3L to "home", 4L to null), keys("categories"))
        assertEquals(mapOf(1L to "paypal", 2L to "card", 3L to "bank_transfer", 4L to null), keys("payment_methods"))
        db.query("SELECT name FROM categories WHERE id = 4").use { c -> c.moveToFirst(); assertEquals("Gimnasio", c.getString(0)) }
    }
}
