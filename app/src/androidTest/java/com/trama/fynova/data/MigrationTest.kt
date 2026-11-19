package com.trama.fynova.data

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.trama.fynova.data.local.FynovaDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * La actualización de la base de datos no puede perder datos del usuario. Se parte de las tablas de la
 * versión 1 que toca la migración y se comprueba el resultado (los esquemas completos se exportan en app/schemas).
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {
    private val name = "migration-test.db"
    private lateinit var helper: SupportSQLiteOpenHelper
    private lateinit var db: SupportSQLiteDatabase

    @Before fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        context.deleteDatabase(name)
        helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, colorArgb INTEGER NOT NULL, isDefault INTEGER NOT NULL)")
                    db.execSQL("CREATE TABLE payment_methods (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)")
                }
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            }).build()
        )
        db = helper.writableDatabase
    }

    @After fun tearDown() {
        helper.close()
        InstrumentationRegistry.getInstrumentation().targetContext.deleteDatabase(name)
    }

    private fun keys(table: String): Map<Long, String?> = db.query("SELECT id, catalog_key FROM $table ORDER BY id").use { c ->
        buildMap { while (c.moveToNext()) put(c.getLong(0), if (c.isNull(1)) null else c.getString(1)) }
    }

    @Test fun migrationFrom1To2AddsCatalogKeysAndKeepsUserData() {
        db.execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (1, 'Entretenimiento', 100, 1)")
        db.execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (2, 'Productivity', 200, 1)")
        db.execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (3, 'Hogar', 300, 1)")
        db.execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (4, 'Gimnasio', 400, 0)")
        db.execSQL("INSERT INTO categories (id, name, colorArgb, isDefault) VALUES (5, 'Hogar', 500, 0)") // propia, mismo nombre
        db.execSQL("INSERT INTO payment_methods (id, name) VALUES (1, 'PayPal')")
        db.execSQL("INSERT INTO payment_methods (id, name) VALUES (2, 'Tarjeta')")
        db.execSQL("INSERT INTO payment_methods (id, name) VALUES (3, 'Bank transfer')")
        db.execSQL("INSERT INTO payment_methods (id, name) VALUES (4, 'Efectivo')")

        FynovaDatabase.MIGRATION_1_2.migrate(db)

        assertEquals(mapOf(1L to "entertainment", 2L to "productivity", 3L to "home", 4L to null, 5L to null), keys("categories"))
        assertEquals(mapOf(1L to "paypal", 2L to "card", 3L to "bank_transfer", 4L to null), keys("payment_methods"))
        db.query("SELECT name FROM categories WHERE id = 4").use { c -> c.moveToFirst(); assertEquals("Gimnasio", c.getString(0)) }
        db.query("SELECT COUNT(*) FROM categories").use { c -> c.moveToFirst(); assertEquals(5, c.getInt(0)) }
    }
}
