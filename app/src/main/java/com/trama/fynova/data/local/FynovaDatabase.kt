package com.trama.fynova.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubscriptionEntity::class,
        PriceChangeEntity::class,
        StatusChangeEntity::class,
        CategoryEntity::class,
        PaymentMethodEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class FynovaDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun paymentMethodDao(): PaymentMethodDao

    companion object {
        const val NAME = "fynova.db"

        fun create(context: Context): FynovaDatabase =
            Room.databaseBuilder(context.applicationContext, FynovaDatabase::class.java, NAME)
                .addCallback(SeedCallback)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()

        /**
         * Versión 2: las categorías y métodos de pago iniciales pasan a tener una clave estable para
         * poder traducirlos. Se reconocen por su nombre original (español o inglés); los datos del usuario no cambian.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE categories ADD COLUMN catalog_key TEXT")
                db.execSQL("ALTER TABLE payment_methods ADD COLUMN catalog_key TEXT")
                db.execSQL("UPDATE categories SET catalog_key = 'entertainment' WHERE isDefault = 1 AND name IN ('Entretenimiento', 'Entertainment')")
                db.execSQL("UPDATE categories SET catalog_key = 'productivity' WHERE isDefault = 1 AND name IN ('Productividad', 'Productivity')")
                db.execSQL("UPDATE categories SET catalog_key = 'home' WHERE isDefault = 1 AND name IN ('Hogar', 'Home')")
                db.execSQL("UPDATE payment_methods SET catalog_key = 'paypal' WHERE name = 'PayPal'")
                db.execSQL("UPDATE payment_methods SET catalog_key = 'card' WHERE name IN ('Tarjeta', 'Card')")
                db.execSQL("UPDATE payment_methods SET catalog_key = 'bank_transfer' WHERE name IN ('Transferencia', 'Bank transfer')")
            }
        }

        /** Versión 3: fecha de fin opcional de una suscripción (null = sin límite); las existentes no cambian. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN endEpochDay INTEGER")
            }
        }

        /** Versión 4: pagado por adelantado hasta una fecha (null = ninguno); las existentes no cambian. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE subscriptions ADD COLUMN paidThroughEpochDay INTEGER")
            }
        }

        /**
         * Métodos de pago iniciales (no son datos de ejemplo). Las categorías ya no se siembran: el catálogo de 70
         * vive en CategoryCatalog y cada una se crea al usarla por primera vez. Los nombres guardados son
         * el valor de reserva en inglés: al mostrarlos se usa la clave, que se traduce al idioma de la app.
         */
        object SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL("INSERT INTO payment_methods (name, catalog_key) VALUES ('PayPal', 'paypal')")
            }
        }
    }
}
