package com.trama.fynova.domain.repository

import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek

interface SubscriptionRepository {
    fun observeAll(): Flow<List<Subscription>>
    fun observe(id: Long): Flow<Subscription?>

    /** Inserta si [Subscription.id] es 0 y actualiza si no. Devuelve el id resultante. */
    suspend fun save(subscription: Subscription): Long
    suspend fun delete(id: Long)
    suspend fun deleteAll()

    /** Cambia la escala de todos los importes guardados al pasar de una divisa con [fromDigits] decimales a otra con [toDigits]. */
    suspend fun rescalePrices(fromDigits: Int, toDigits: Int)
}

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>

    /** Inserta si [Category.id] es 0 y actualiza si no. Devuelve el id resultante. */
    suspend fun save(category: Category): Long

    /** Devuelve el id de la categoría con la misma clave que [template] y, si aún no existe, la crea. */
    suspend fun findOrCreate(template: Category): Long

    /** Las suscripciones de la categoría borrada pasan a "sin categoría". */
    suspend fun delete(id: Long)
}

interface PaymentMethodRepository {
    fun observeAll(): Flow<List<PaymentMethod>>
    suspend fun save(method: PaymentMethod): Long

    /** Devuelve el id del método con la misma clave que [template] y, si aún no existe, lo crea. */
    suspend fun findOrCreate(template: PaymentMethod): Long

    /** Las suscripciones con ese método pasan a "sin método". */
    suspend fun delete(id: Long)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setPrimaryColor(argb: Long?)
    suspend fun setCurrency(code: String)
    suspend fun setFirstDayOfWeek(day: DayOfWeek)
    suspend fun setRemindersEnabled(enabled: Boolean)
    suspend fun setDefaultReminderDays(days: Int)
    suspend fun setLanguageTag(tag: String?)
    suspend fun setUpcomingDays(days: Int)
    suspend fun setReminderMinutes(minutes: Int)

    /** Claves de los avisos ya entregados (`Reminder.key`): así un mismo aviso nunca suena dos veces. */
    suspend fun deliveredReminders(): Set<String>
    suspend fun replaceDeliveredReminders(keys: Set<String>)

    /** Falso hasta que se hace la primera revisión de avisos; esa primera pasada marca lo atrasado sin avisar (ver ReminderChecker). */
    suspend fun reminderBaselineDone(): Boolean
    suspend fun setReminderBaselineDone(done: Boolean)
}
