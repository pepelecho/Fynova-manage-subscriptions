package com.trama.fynova.di

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import com.trama.fynova.data.local.FynovaDatabase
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
}
