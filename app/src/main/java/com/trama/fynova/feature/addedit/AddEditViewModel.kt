package com.trama.fynova.feature.addedit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.trama.fynova.core.util.MoneyParser
import com.trama.fynova.di.AppContainer
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.core.designsystem.CatalogCategory
import com.trama.fynova.core.designsystem.CatalogPaymentMethod
import com.trama.fynova.core.designsystem.PaymentMethodCatalog
import com.trama.fynova.core.designsystem.CategoryCatalog
import com.trama.fynova.domain.model.Category
import com.trama.fynova.domain.model.PaymentMethod
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.usecase.SubscriptionBuilder
import com.trama.fynova.domain.usecase.PriceScope
import com.trama.fynova.domain.usecase.SubscriptionDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Lo que el usuario ha escrito en el formulario. */
/** Lo que el diálogo de alcance del precio necesita mostrar. */
data class PriceScopeInfo(val oldMinor: Long, val newMinor: Long, val impact: SubscriptionBuilder.PrepaidImpact?, val monthly: Boolean)

data class FormState(
    val loaded: Boolean = false,
    val name: String = "",
    val provider: String = "",
    val logoPath: String? = null,
    val priceText: String = "",
    val period: BillingPeriod = BillingPeriod.MONTHLY,
    val startDate: LocalDate = LocalDate.now(),
    /** Fecha de fin opcional: null = sin límite (no es obligatoria ni se rellena sola). */
    val endDate: LocalDate? = null,
    val paymentMethodId: Long? = null,
    val categoryId: Long? = null,
    val notes: String = "",
    val reminderEnabled: Boolean = true,
    val showErrors: Boolean = false,
    val saving: Boolean = false,
    val saved: Boolean = false,
    /** Id de la suscripción recién guardada (para abrir su detalle tras duplicar). */
    val savedId: Long? = null,
    /** Se está preguntando a qué cobros afecta el nuevo precio. */
    val askPriceScope: Boolean = false,
    /** Se está avisando de que cambiar inicio o periodicidad quita los meses marcados como pagados. */
    val askDropPaid: Boolean = false,
    /** Datos del diálogo de alcance del precio (precio anterior, nuevo y efecto sobre lo ya pagado por adelantado). */
    val priceScopeInfo: PriceScopeInfo? = null,
)

data class AddEditUiState(
    val isEditing: Boolean,
    val form: FormState,
    val currencyCode: String,
    val categories: List<Category>,
    val paymentMethods: List<PaymentMethod>,
    val providerSuggestions: List<String>,
) {
    val nameError: Boolean get() = form.showErrors && form.name.isBlank()
    val priceError: Boolean get() = form.showErrors && (MoneyParser.parse(form.priceText, currencyCode) ?: 0L) <= 0L
    val endDateError: Boolean get() = form.endDate != null && form.endDate < form.startDate
}

class AddEditViewModel(
    private val container: AppContainer,
    private val subscriptionId: Long?,
    /** Si no es null (y no se edita), el formulario se abre con los datos de esa suscripción para crear una copia nueva. */
    private val duplicateOf: Long? = null,
    /** Sufijo del nombre de la copia, ya traducido (p. ej. «(copia)»). */
    private val copySuffix: String = "",
) : ViewModel() {

    private val form = MutableStateFlow(FormState(startDate = LocalDate.now(container.clock)))
    private var original: Subscription? = null
    /** El usuario ya aceptó que cambiar inicio o periodicidad quite los meses marcados como pagados. */
    private var dropConfirmed = false
    private var originalLogoPath: String? = null

    /** Imagen copiada para el duplicado: si el formulario se cierra sin guardar, se borra para no dejar archivos sueltos. */
    private var duplicatedLogoPath: String? = null

    val uiState: StateFlow<AddEditUiState> = combine(
        form,
        container.categories.observeAll(),
        container.paymentMethods.observeAll(),
        container.settings.settings,
        container.subscriptions.observeAll(),
    ) { f, categories, methods, settings, subs ->
        val query = f.provider.trim()
        val suggestions = if (query.isEmpty()) emptyList() else subs.mapNotNull { it.provider }
            .distinct()
            .filter { it.contains(query, ignoreCase = true) && !it.equals(query, ignoreCase = true) }
            .take(4)
        AddEditUiState(subscriptionId != null, f, settings.currencyCode, categories, methods, suggestions)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5_000),
        AddEditUiState(subscriptionId != null, form.value, "EUR", emptyList(), emptyList(), emptyList()),
    )

    init {
        viewModelScope.launch {
            val settings = container.settings.settings.first()
            val existing = (subscriptionId ?: duplicateOf)?.let { container.subscriptions.observe(it).first() }
            if (existing != null && subscriptionId == null) {
                // Duplicar: mismos datos, sin fecha de fin y empezando donde acaba la original (o hoy); el precio es el vigente hoy
                val today = LocalDate.now(container.clock)
                duplicatedLogoPath = existing.logoUri?.let { container.logos.copy(it) }
                form.value = FormState(
                    loaded = true,
                    name = "${existing.name} $copySuffix".trim().take(MAX_NAME),
                    provider = existing.provider.orEmpty(),
                    logoPath = duplicatedLogoPath,
                    priceText = MoneyParser.toInputText(existing.priceOn(today), settings.currencyCode),
                    period = existing.period,
                    startDate = existing.endDate?.plusDays(1) ?: today,
                    paymentMethodId = existing.paymentMethodId,
                    categoryId = existing.categoryId,
                    notes = existing.notes,
                    reminderEnabled = existing.reminderEnabled,
                )
            } else if (existing != null) {
                original = existing
                originalLogoPath = existing.logoUri
                form.value = FormState(
                    loaded = true,
                    name = existing.name,
                    provider = existing.provider.orEmpty(),
                    logoPath = existing.logoUri,
                    priceText = MoneyParser.toInputText(SubscriptionBuilder.referencePrice(existing, LocalDate.now(container.clock)), settings.currencyCode),
                    period = existing.period,
                    startDate = existing.startDate,
                    paymentMethodId = existing.paymentMethodId,
                    categoryId = existing.categoryId,
                    notes = existing.notes,
                    reminderEnabled = existing.reminderEnabled,
                    endDate = existing.endDate,
                )
            } else {
                // PayPal es el método predeterminado de una suscripción nueva (se crea si aún no existe).
                val defaultMethodId = with(PaymentMethodCatalog) {
                    container.paymentMethods.findOrCreate(find(DEFAULT_KEY)!!.toPaymentMethod())
                }
                form.update {
                    it.copy(
                        loaded = true,
                        reminderEnabled = settings.remindersEnabled,
                        paymentMethodId = defaultMethodId,
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) = form.update { it.copy(name = value.take(MAX_NAME)) }
    fun onProviderChange(value: String) = form.update { it.copy(provider = value.take(MAX_NAME)) }
    fun onPriceChange(value: String) = form.update { it.copy(priceText = MoneyParser.sanitize(value, uiState.value.currencyCode)) }
    fun onPeriodChange(value: BillingPeriod) = form.update { it.copy(period = value) }
    fun onStartDateChange(value: LocalDate) = form.update { it.copy(startDate = value) }
    fun onEndDateChange(value: LocalDate?) = form.update { it.copy(endDate = value) }
    fun onPaymentMethodChange(value: Long?) = form.update { it.copy(paymentMethodId = value) }

    /** Los métodos del catálogo se crean en la base de datos al elegirlos por primera vez. */
    fun onCatalogPaymentMethodPicked(entry: CatalogPaymentMethod) {
        viewModelScope.launch {
            val id = with(PaymentMethodCatalog) { container.paymentMethods.findOrCreate(entry.toPaymentMethod()) }
            form.update { it.copy(paymentMethodId = id) }
        }
    }

    /** Quita la foto elegida (la guardada se borra del disco al guardar la suscripción; una recién elegida y sin guardar, ya). */
    fun onLogoRemoved() {
        val previous = form.value.logoPath ?: return
        form.update { it.copy(logoPath = null) }
        if (previous != originalLogoPath) viewModelScope.launch { container.logos.delete(previous) }
    }
    fun onCategoryChange(value: Long?) = form.update { it.copy(categoryId = value) }

    /** Las categorías del catálogo se crean en la base de datos al elegirlas por primera vez. */
    fun onCatalogCategoryPicked(entry: CatalogCategory) {
        viewModelScope.launch {
            val id = with(CategoryCatalog) { container.categories.findOrCreate(entry.toCategory()) }
            form.update { it.copy(categoryId = id) }
        }
    }
    fun onNotesChange(value: String) = form.update { it.copy(notes = value.take(MAX_NOTES)) }
    fun onReminderChange(value: Boolean) = form.update { it.copy(reminderEnabled = value) }

    fun onLogoPicked(uri: Uri) {
        viewModelScope.launch {
            val path = container.logos.import(uri) ?: return@launch
            val previous = form.value.logoPath
            form.update { it.copy(logoPath = path) }
            if (previous != originalLogoPath) container.logos.delete(previous) // descarta una elección anterior no guardada
        }
    }

    fun onDismissPriceScope() {
        dropConfirmed = false
        form.update { it.copy(askPriceScope = false, priceScopeInfo = null) }
    }

    fun onDismissDropPaid() = form.update { it.copy(askDropPaid = false) }

    fun onConfirmDropPaid() {
        dropConfirmed = true
        form.update { it.copy(askDropPaid = false) }
        onSave()
    }

    /** [scope] es la elección del usuario cuando se cambia el precio de una suscripción que ya tiene cobros pasados. */
    fun onSave(scope: PriceScope? = null) {
        val f = form.value
        if (f.saving || !f.loaded) return
        val currency = uiState.value.currencyCode
        val price = MoneyParser.parse(f.priceText, currency) ?: 0L
        if (f.name.isBlank() || price <= 0L || uiState.value.endDateError) {
            form.update { it.copy(showErrors = true) }
            return
        }
        val todayNow = LocalDate.now(container.clock)
        val before = original
        val draft = SubscriptionDraft(
            name = f.name,
            provider = f.provider,
            logoUri = f.logoPath,
            priceMinor = price,
            period = f.period,
            startDate = f.startDate,
            paymentMethodId = f.paymentMethodId,
            categoryId = f.categoryId,
            notes = f.notes,
            reminderEnabled = f.reminderEnabled,
            endDate = f.endDate,
        )
        if (before != null && !dropConfirmed && SubscriptionBuilder.dropsPrepayments(before, draft, todayNow)) {
            form.update { it.copy(askDropPaid = true) }
            return
        }
        if (scope == null && before != null && f.startDate < todayNow && price != SubscriptionBuilder.referencePrice(before, todayNow)) {
            val info = PriceScopeInfo(
                oldMinor = SubscriptionBuilder.referencePrice(before, todayNow),
                newMinor = price,
                impact = SubscriptionBuilder.prepaidImpact(before, draft, todayNow),
                monthly = f.period == BillingPeriod.MONTHLY,
            )
            form.update { it.copy(askPriceScope = true, priceScopeInfo = info) }
            return
        }
        form.update { it.copy(saving = true, askPriceScope = false, priceScopeInfo = null) }
        viewModelScope.launch {
            val today = todayNow
            val subscription = original?.let { SubscriptionBuilder.update(it, draft, today, scope ?: PriceScope.UPCOMING) } ?: SubscriptionBuilder.create(draft)
            val savedId = container.subscriptions.save(subscription)
            if (originalLogoPath != null && originalLogoPath != f.logoPath) container.logos.delete(originalLogoPath)
            form.update { it.copy(saving = false, saved = true, savedId = savedId) }
        }
    }

    override fun onCleared() {
        val unsaved = duplicatedLogoPath?.takeIf { !form.value.saved && form.value.logoPath == it }
        if (unsaved != null) kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { container.logos.delete(unsaved) }
    }

    private companion object {
        const val MAX_NAME = 60
        const val MAX_NOTES = 250
    }
}
