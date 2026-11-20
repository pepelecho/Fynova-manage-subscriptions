package com.trama.fynova.core.designsystem

import androidx.annotation.StringRes
import com.trama.fynova.R
import com.trama.fynova.domain.model.PaymentMethod

/**
 * Método de pago del catálogo. [key] es la clave estable que viaja en copias de seguridad e importaciones (no se traduce
 * ni se cambia nunca); [englishName] es el nombre de reserva que se guarda en la base de datos.
 */
data class CatalogPaymentMethod(val key: String, @StringRes val nameRes: Int, val englishName: String)

/**
 * Catálogo de 17 métodos de pago, en el orden en que se ofrecen. Como las categorías, cada uno se crea en la base de datos
 * la primera vez que se elige ([toPaymentMethod]). PayPal es el predeterminado al crear una suscripción nueva.
 * Los nombres comerciales (PayPal, Bizum…) no se traducen. Si añades uno, actualiza las 6 traducciones
 * (lo comprueba PaymentMethodCatalogTest).
 */
object PaymentMethodCatalog {
    const val DEFAULT_KEY = "paypal"

    val all: List<CatalogPaymentMethod> = listOf(
        CatalogPaymentMethod("cash", R.string.pm_cash, "Cash"),
        CatalogPaymentMethod("credit_card", R.string.pm_credit_card, "Credit card"),
        CatalogPaymentMethod("debit_card", R.string.pm_debit_card, "Debit card"),
        CatalogPaymentMethod("paypal", R.string.pm_paypal, "PayPal"),
        CatalogPaymentMethod("google_pay", R.string.pm_google_pay, "Google Pay"),
        CatalogPaymentMethod("apple_pay", R.string.pm_apple_pay, "Apple Pay"),
        CatalogPaymentMethod("stripe", R.string.pm_stripe, "Stripe"),
        CatalogPaymentMethod("bank_transfer", R.string.pm_bank_transfer, "Bank transfer"),
        CatalogPaymentMethod("crypto", R.string.pm_crypto, "Crypto"),
        CatalogPaymentMethod("mobile_payment", R.string.pm_mobile_payment, "Mobile payment"),
        CatalogPaymentMethod("alipay", R.string.pm_alipay, "Alipay"),
        CatalogPaymentMethod("wechat", R.string.pm_wechat, "WeChat"),
        CatalogPaymentMethod("bizum", R.string.pm_bizum, "Bizum"),
        CatalogPaymentMethod("sepa", R.string.pm_sepa, "SEPA"),
        CatalogPaymentMethod("klarna", R.string.pm_klarna, "Klarna"),
        CatalogPaymentMethod("venmo", R.string.pm_venmo, "Venmo"),
        CatalogPaymentMethod("interac", R.string.pm_interac, "Interac"),
    )

    private val byKey: Map<String, CatalogPaymentMethod> = all.associateBy { it.key }

    fun find(key: String?): CatalogPaymentMethod? = key?.let(byKey::get)

    /** Posición en el catálogo (los que no son del catálogo van después, en el orden que tengan). */
    fun order(key: String?): Int = all.indexOfFirst { it.key == key }.let { if (it < 0) all.size else it }

    fun CatalogPaymentMethod.toPaymentMethod() = PaymentMethod(id = 0, name = englishName, key = key)
}
