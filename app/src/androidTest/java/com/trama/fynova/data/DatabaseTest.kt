package com.trama.fynova.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.trama.fynova.core.designsystem.CategoryCatalog
import com.trama.fynova.data.local.FynovaDatabase
import com.trama.fynova.data.repository.RoomCategoryRepository
import com.trama.fynova.data.repository.RoomPaymentMethodRepository
import com.trama.fynova.data.repository.RoomSubscriptionRepository
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: FynovaDatabase
    private lateinit var subs: RoomSubscriptionRepository
    private lateinit var cats: RoomCategoryRepository
    private lateinit var methods: RoomPaymentMethodRepository

    @Before fun setUp() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, FynovaDatabase::class.java)
            .addCallback(FynovaDatabase.Companion.SeedCallback)
            .build()
        subs = RoomSubscriptionRepository(db.subscriptionDao())
        cats = RoomCategoryRepository(db.categoryDao())
        methods = RoomPaymentMethodRepository(db.paymentMethodDao())
    }

    @After fun tearDown() = db.close()

    private fun sample(categoryId: Long? = null, methodId: Long? = null) = Subscription(
        id = 0,
        name = "Spotify",
        categoryId = categoryId,
        startDate = LocalDate.of(2026, 1, 17),
        period = BillingPeriod.MONTHLY,
        priceHistory = listOf(PricePoint(LocalDate.of(2026, 1, 17), 1099)),
        paymentMethodId = methodId,
    )

    @Test fun seedsPaymentMethodsAndLeavesCategoriesToTheCatalog() = runBlocking {
        assertTrue(cats.observeAll().first().isEmpty())
        assertEquals(listOf("paypal"), methods.observeAll().first().map { it.key }) // los demás se crean al elegirlos
    }

    private suspend fun catalogId(key: String) = with(CategoryCatalog) { cats.findOrCreate(CategoryCatalog.find(key)!!.toCategory()) }

    @Test fun catalogCategoryIsCreatedOnceAndFoundByKey() = runBlocking {
        val first = catalogId("electricity")
        assertEquals(first, catalogId("electricity"))
        assertTrue(catalogId("water") != first)
        val row = cats.observeAll().first().first { it.id == first }
        assertEquals("electricity", row.key)
        assertEquals("Electricity", row.name)
        assertEquals(2, cats.observeAll().first().size)
    }

    @Test fun paymentMethodsFromTheCatalogAreCreatedOnceAndFoundByKey() = runBlocking {
        val bizum = with(com.trama.fynova.core.designsystem.PaymentMethodCatalog) { methods.findOrCreate(find("bizum")!!.toPaymentMethod()) }
        assertEquals(bizum, with(com.trama.fynova.core.designsystem.PaymentMethodCatalog) { methods.findOrCreate(find("bizum")!!.toPaymentMethod()) })
        val paypal = methods.observeAll().first().single { it.key == "paypal" }.id
        assertEquals(paypal, with(com.trama.fynova.core.designsystem.PaymentMethodCatalog) { methods.findOrCreate(find("paypal")!!.toPaymentMethod()) })
        assertEquals(listOf("paypal", "bizum"), methods.observeAll().first().map { it.key })
    }

    @Test fun savedSubscriptionIsReadBackWithHistory() = runBlocking {
        val id = subs.save(sample())
        assertTrue(id > 0)
        assertEquals(sample().copy(id = id), subs.observe(id).first())
    }

    @Test fun updateReplacesHistoryWithoutDuplicating() = runBlocking {
        val id = subs.save(sample())
        val updated = sample().copy(
            id = id,
            priceHistory = listOf(PricePoint(LocalDate.of(2026, 1, 17), 1099), PricePoint(LocalDate.of(2026, 5, 1), 1199)),
            statusHistory = listOf(StatusChange(LocalDate.of(2026, 8, 1), SubscriptionStatus.CANCELED)),
        )
        subs.save(updated)
        subs.save(updated) // guardar dos veces no debe duplicar filas hijas
        val read = subs.observe(id).first()!!
        assertEquals(2, read.priceHistory.size)
        assertEquals(1, read.statusHistory.size)
        assertEquals(1, subs.observeAll().first().size)
    }

    @Test fun rescalingPricesChangesEveryPriceHistoryEntryAndNeverLeavesZero() = runBlocking {
        val id = subs.save(sample().copy(priceHistory = listOf(PricePoint(LocalDate.of(2026, 1, 17), 1099), PricePoint(LocalDate.of(2026, 5, 1), 30))))
        subs.rescalePrices(2, 0)
        assertEquals(listOf(11L, 1L), subs.observe(id).first()!!.priceHistory.map { it.priceMinor })
        subs.rescalePrices(0, 3)
        assertEquals(listOf(11000L, 1000L), subs.observe(id).first()!!.priceHistory.map { it.priceMinor })
        subs.rescalePrices(3, 3)
        assertEquals(listOf(11000L, 1000L), subs.observe(id).first()!!.priceHistory.map { it.priceMinor })
    }

    @Test fun deletingSubscriptionRemovesIt() = runBlocking {
        val id = subs.save(sample())
        subs.delete(id)
        assertNull(subs.observe(id).first())
    }

    @Test fun deletingCategoryLeavesSubscriptionUncategorized() = runBlocking {
        val categoryId = catalogId("streaming")
        val id = subs.save(sample(categoryId = categoryId))
        cats.delete(categoryId)
        assertNull(subs.observe(id).first()!!.categoryId)
    }

    @Test fun deletingPaymentMethodLeavesSubscriptionWithoutMethod() = runBlocking {
        val methodId = methods.observeAll().first().first().id
        val id = subs.save(sample(methodId = methodId))
        methods.delete(methodId)
        assertNull(subs.observe(id).first()!!.paymentMethodId)
    }

    @Test fun observeAllEmitsWhenDataChanges() = runBlocking {
        assertTrue(subs.observeAll().first().isEmpty())
        subs.save(sample())
        assertEquals(1, subs.observeAll().first().size)
        subs.deleteAll()
        assertTrue(subs.observeAll().first().isEmpty())
    }
}
