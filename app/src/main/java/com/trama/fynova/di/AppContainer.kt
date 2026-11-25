package com.trama.fynova.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.trama.fynova.data.backup.BackupManager
import com.trama.fynova.data.backup.BackupStore
import com.trama.fynova.data.local.FynovaDatabase
import com.trama.fynova.data.logo.LogoStorage
import com.trama.fynova.domain.model.StatusFilter
import kotlinx.coroutines.flow.MutableStateFlow
import com.trama.fynova.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import android.os.Build
import com.trama.fynova.core.locale.LocalizedContext
import com.trama.fynova.notifications.ReminderAlarms
import com.trama.fynova.notifications.ReminderChecker
import com.trama.fynova.notifications.ReminderNotifier
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Clock
import com.trama.fynova.data.prefs.DataStoreSettingsRepository
import com.trama.fynova.data.repository.RoomCategoryRepository
import com.trama.fynova.data.repository.RoomPaymentMethodRepository
import com.trama.fynova.data.repository.RoomSubscriptionRepository
import com.trama.fynova.domain.repository.CategoryRepository
import com.trama.fynova.domain.repository.PaymentMethodRepository
import com.trama.fynova.domain.repository.SettingsRepository
import com.trama.fynova.domain.repository.SubscriptionRepository

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

/** Inyección manual de dependencias: un único punto donde se construyen los repositorios. */
class AppContainer(context: Context) {
    private val database = FynovaDatabase.create(context)

    val subscriptions: SubscriptionRepository = RoomSubscriptionRepository(database.subscriptionDao())
    val categories: CategoryRepository = RoomCategoryRepository(database.categoryDao())
    val paymentMethods: PaymentMethodRepository = RoomPaymentMethodRepository(database.paymentMethodDao())
    val settings: SettingsRepository = DataStoreSettingsRepository(context.applicationContext.settingsDataStore)
    val logos = LogoStorage(context)
    val reminderScheduler = ReminderScheduler(context.applicationContext)

    /** Reloj único de la app: permite fijar "hoy" en las pruebas. */
    val clock: Clock = Clock.systemDefaultZone()

    private val todayState = MutableStateFlow(java.time.LocalDate.now(clock))

    /** Vuelve a leer «hoy» (al volver a la app o pasada la medianoche): las pantallas que dependen de la fecha se recalculan solas. */
    fun refreshToday() { todayState.value = java.time.LocalDate.now(clock) }

    /** Las suscripciones, re-emitidas cuando cambia el día para que «pagado/pendiente», próximos cobros, etc. no queden desfasados. */
    val subscriptionsToday: kotlinx.coroutines.flow.Flow<List<com.trama.fynova.domain.model.Subscription>>
        get() = combine(subscriptions.observeAll(), todayState) { subs, _ -> subs }

    fun subscriptionToday(id: Long): kotlinx.coroutines.flow.Flow<com.trama.fynova.domain.model.Subscription?> =
        combine(subscriptions.observe(id), todayState) { sub, _ -> sub }

    /** Revisa y muestra los avisos de cobro pendientes (a la hora elegida, al abrir la app y al cambiar suscripciones). */
    val reminderChecker = ReminderChecker(
        settings, subscriptions, clock,
        cancelStale = { validKeys -> ReminderNotifier(context.applicationContext).cancelStale(validKeys) },
    ) { reminders, s, today ->
        // Android 13 y superiores aplican el idioma de la app a todo el proceso; en versiones anteriores se usa la copia guardada.
        val localized = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) LocalizedContext.wrap(context.applicationContext, s.languageTag) else context.applicationContext
        ReminderNotifier(localized).show(reminders, s.currencyCode, today)
    }

    /** Alarma exacta del próximo aviso (ver ReminderAlarms). */
    val reminderAlarms = ReminderAlarms(context.applicationContext, settings, clock)

    /** Un ciclo completo: muestra lo que toca, retira lo residual y deja programada la alarma del siguiente aviso. */
    suspend fun runReminderCycle() {
        runCatching { reminderChecker.check() }
        runCatching { reminderAlarms.reschedule() }
    }

    /** Alcance de tareas que viven tanto como la app (no de una pantalla). */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Mantiene la revisión diaria de avisos sincronizada con el interruptor y la hora de Recordatorios. */
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    fun startReminderSync() {
        // Comprueba cada medio minuto si ha cambiado el día (si no cambia, no se emite nada)
        appScope.launch { while (true) { kotlinx.coroutines.delay(30_000); refreshToday() } }
        appScope.launch {
            var first = true
            settings.settings.map { it.remindersEnabled to it.reminderMinutes }.distinctUntilChanged().collect { (enabled, minutes) ->
                // La primera lectura solo asegura que haya una revisión programada; los cambios posteriores sí reprograman.
                reminderScheduler.sync(enabled, minutes, replace = !first)
                first = false
            }
        }
        // Revisión inmediata al abrir la app y cada vez que cambian las suscripciones o la hora del aviso: si el momento de un
        // aviso ya pasó (suscripción nueva, fecha cambiada, móvil apagado) sale enseguida; ReminderChecker evita las repeticiones.
        appScope.launch {
            combine(subscriptions.observeAll(), settings.settings.map { Triple(it.reminderMinutes, it.remindersEnabled, it.reminderDaysBefore) }.distinctUntilChanged()) { _, _ -> Unit }
                .debounce(800)
                .collect { runReminderCycle() }
        }
    }

    /** Mensaje de un solo uso: otra pantalla pide a Mis suscripciones abrir con un filtro. */
    val subscriptionFilterRequests = MutableStateFlow<StatusFilter?>(null)

    /** Mensaje de un solo uso: Inicio pide al Calendario abrir en vista de lista ("Ver todos"). */
    val calendarListRequests = MutableStateFlow(false)

    /** Se emite la ruta de una pestaña cuando se vuelve a pulsar estando ya en ella: la pantalla sube al principio. */
    val tabReselected = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 1)

    val backup = BackupManager(context.applicationContext, BackupStore(database), subscriptions, categories, paymentMethods, settings, logos, clock)
}
