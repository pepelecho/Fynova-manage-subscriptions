package com.trama.fynova.data.backup

import android.content.Context
import android.net.Uri
import com.trama.fynova.core.locale.LocalizedContext
import com.trama.fynova.core.util.CurrencyCatalog
import com.trama.fynova.core.util.MoneyScale
import com.trama.fynova.data.logo.LogoStorage
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.repository.CategoryRepository
import com.trama.fynova.domain.repository.PaymentMethodRepository
import com.trama.fynova.domain.repository.SettingsRepository
import com.trama.fynova.domain.repository.SubscriptionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Copias de seguridad, importación y exportación. Lee y escribe archivos elegidos por el usuario
 * con el selector del sistema (URI de contenido), sin permisos de almacenamiento.
 * Antes de tocar los datos se lee y valida el archivo entero: un archivo malo nunca cambia nada.
 */
class BackupManager(
    private val context: Context,
    private val store: BackupStore,
    private val subscriptions: SubscriptionRepository,
    private val categories: CategoryRepository,
    private val paymentMethods: PaymentMethodRepository,
    private val settings: SettingsRepository,
    private val logos: LogoStorage,
    private val clock: Clock,
) {
    suspend fun createBackup(uri: Uri) {
        val subs = subscriptions.observeAll().first()
        val file = BackupFile(
            version = BackupJson.CURRENT_VERSION,
            exportedAt = LocalDateTime.now(clock).withNano(0),
            settings = settings.settings.first(),
            categories = categories.observeAll().first(),
            paymentMethods = paymentMethods.observeAll().first(),
            subscriptions = subs.map { s -> BackupSubscription(s, s.logoUri?.let { logos.readBytes(it) }) },
        )
        write(uri, BackupJson.encode(file))
    }

    /** Lee y valida una copia sin modificar nada. Lanza [BackupFormatException] si no es válida. */
    suspend fun readBackup(uri: Uri): BackupFile = BackupJson.decode(read(uri))

    /** Reemplaza todos los datos y ajustes por los de la copia. */
    suspend fun restore(file: BackupFile) {
        val oldLogos = subscriptions.observeAll().first().mapNotNull { it.logoUri }
        val withLogos = file.subscriptions.map { item -> item.subscription.copy(logoUri = item.logoPng?.let { logos.saveBytes(it) }) }
        try {
            store.replaceAll(file.categories, file.paymentMethods, withLogos)
        } catch (e: Exception) {
            withLogos.forEach { logos.delete(it.logoUri) } // la transacción no cambió nada: se descartan las imágenes nuevas
            throw e
        }
        oldLogos.forEach { logos.delete(it) }
        with(settings) {
            val s = file.settings
            setThemeMode(s.themeMode)
            setPrimaryColor(s.primaryColorArgb)
            setCurrency(s.currencyCode)
            setFirstDayOfWeek(s.firstDayOfWeek)
            setRemindersEnabled(s.remindersEnabled)
            setReminderDaysBefore(s.reminderDaysBefore)
            setUpcomingDays(s.upcomingDays)
            setReminderMinutes(s.reminderMinutes)
        }
        resetReminderState(clearDelivered = true)
    }

    /** Qué pasaría al importar [file] sin borrar nada: cuántas suscripciones nuevas y cuántas ya existen. */
    suspend fun previewMerge(file: BackupFile): MergeResult =
        BackupMerge.plan(subscriptions.observeAll().first(), file.subscriptions).result

    /** Añade las suscripciones nuevas de la copia, reutilizando categorías y métodos de pago por nombre. */
    suspend fun mergeImport(file: BackupFile): MergeResult {
        val plan = BackupMerge.plan(subscriptions.observeAll().first(), file.subscriptions)
        val existingCategories = categories.observeAll().first().toMutableList()
        val existingMethods = paymentMethods.observeAll().first().toMutableList()
        val categoryMap = mutableMapOf<Long, Long>()
        val methodMap = mutableMapOf<Long, Long>()

        suspend fun categoryFor(oldId: Long?): Long? {
            val source = file.categories.firstOrNull { it.id == oldId } ?: return null
            return categoryMap.getOrPut(source.id) {
                existingCategories.firstOrNull { source.key != null && it.key == source.key }?.id
                    ?: existingCategories.firstOrNull { it.name.equals(source.name, ignoreCase = true) }?.id
                    ?: categories.save(source.copy(id = 0, isDefault = false)).also { existingCategories += source.copy(id = it) }
            }
        }

        suspend fun methodFor(oldId: Long?): Long? {
            val source = file.paymentMethods.firstOrNull { it.id == oldId } ?: return null
            return methodMap.getOrPut(source.id) {
                existingMethods.firstOrNull { source.key != null && it.key == source.key }?.id
                    ?: existingMethods.firstOrNull { it.name.equals(source.name, ignoreCase = true) }?.id
                    ?: paymentMethods.save(source.copy(id = 0)).also { existingMethods += source.copy(id = it) }
            }
        }

        // Si la copia está en otra divisa, sus importes se reescalan a la unidad menor de la actual (se conserva el número).
        val fromDigits = file.settings.currencyCode.let { if (CurrencyCatalog.isSupported(it)) CurrencyCatalog.digits(it) else null }
        val toDigits = settings.settings.first().currencyCode.let { if (CurrencyCatalog.isSupported(it)) CurrencyCatalog.digits(it) else null }
        fun scaled(s: Subscription) = if (fromDigits == null || toDigits == null || fromDigits == toDigits) s else
            s.copy(
                priceHistory = s.priceHistory.map { it.copy(priceMinor = MoneyScale.rescale(it.priceMinor, fromDigits, toDigits)) },
                // Los pagos anticipados guardan su importe: se reescala igual que los precios
                prepayments = s.prepayments.map { it.copy(amountMinor = MoneyScale.rescale(it.amountMinor, fromDigits, toDigits)) },
            )

        plan.toAdd.forEach { item ->
            val s = scaled(item.subscription)
            subscriptions.save(
                s.copy(
                    id = 0,
                    categoryId = categoryFor(s.categoryId),
                    paymentMethodId = methodFor(s.paymentMethodId),
                    logoUri = item.logoPng?.let { logos.saveBytes(it) },
                )
            )
        }
        resetReminderState(clearDelivered = false)
        return plan.result
    }

    suspend fun exportCsv(uri: Uri) {
        val text = CsvExporter.encode(
            subs = subscriptions.observeAll().first(),
            categories = categories.observeAll().first(),
            methods = paymentMethods.observeAll().first(),
            currencyCode = settings.settings.first().currencyCode,
            today = LocalDate.now(clock),
            labels = AndroidCsvLabels(LocalizedContext.wrap(context)),
        )
        write(uri, text)
    }

    /** Borra todas las suscripciones (y sus imágenes). Categorías, métodos de pago y ajustes se conservan. */
    suspend fun resetSubscriptions() {
        val oldLogos = subscriptions.observeAll().first().mapNotNull { it.logoUri }
        subscriptions.deleteAll()
        oldLogos.forEach { logos.delete(it) }
        resetReminderState(clearDelivered = true)
    }

    /**
     * Tras restaurar o borrar suscripciones los identificadores cambian: se olvidan los avisos entregados. Las suscripciones
     * restauradas o importadas avisan igual que las nuevas (ver ReminderChecker).
     */
    private suspend fun resetReminderState(clearDelivered: Boolean) {
        if (clearDelivered) settings.replaceDeliveredReminders(emptySet())
    }

    private suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: error("Could not open the file for writing")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: throw BackupFormatException(BackupError.CANNOT_OPEN)
        stream.use { input ->
            // Lectura con tope (readNBytes solo existe desde Android 13): un archivo enorme se rechaza sin cargarlo entero
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                out.write(buffer, 0, n)
                if (out.size() > MAX_BYTES) throw BackupFormatException(BackupError.TOO_LARGE)
            }
            String(out.toByteArray(), Charsets.UTF_8)
        }
    }

    private companion object {
        const val MAX_BYTES = 64 * 1024 * 1024
    }
}
