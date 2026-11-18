package com.trama.fynova.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubscriptionEntity::class,
        PriceChangeEntity::class,
        StatusChangeEntity::class,
        CategoryEntity::class,
        PaymentMethodEntity::class,
    ],
    version = 1,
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
                .build()

        /** Datos iniciales editables por el usuario (no son datos de ejemplo). */
        object SeedCallback : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                // Colores ARGB tomados de las capturas: azul, morado y azul claro.
                db.execSQL("INSERT INTO categories (name, colorArgb, isDefault) VALUES ('Entretenimiento', ${0xFF1D4ED8}, 1)")
                db.execSQL("INSERT INTO categories (name, colorArgb, isDefault) VALUES ('Productividad', ${0xFFA78BFA}, 1)")
                db.execSQL("INSERT INTO categories (name, colorArgb, isDefault) VALUES ('Hogar', ${0xFFA5C0FA}, 1)")
                db.execSQL("INSERT INTO payment_methods (name) VALUES ('PayPal')")
                db.execSQL("INSERT INTO payment_methods (name) VALUES ('Tarjeta')")
                db.execSQL("INSERT INTO payment_methods (name) VALUES ('Transferencia')")
            }
        }
    }
}
