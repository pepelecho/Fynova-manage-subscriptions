package com.trama.fynova.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.trama.fynova.data.local.FynovaDatabase
import com.trama.fynova.data.logo.LogoStorage
import com.trama.fynova.domain.model.StatusFilter
import kotlinx.coroutines.flow.MutableStateFlow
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

    /** Mensaje de un solo uso: otra pantalla pide a Mis suscripciones abrir con un filtro. */
    val subscriptionFilterRequests = MutableStateFlow<StatusFilter?>(null)

    /** Reloj único de la app: permite fijar "hoy" en las pruebas. */
    val clock: Clock = Clock.systemDefaultZone()
}
