package com.trama.fynova.domain.model

/**
 * Categoría de suscripciones. [colorArgb] es un color ARGB empaquetado (0xAARRGGBB).
 * Las categorías iniciales llevan una [key] estable ("entertainment"…): su nombre se traduce al idioma
 * del usuario al mostrarlo. Las creadas por el usuario no tienen clave y se muestran con su [name].
 */
data class Category(
    val id: Long,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean = false,
    val key: String? = null,
)

/** Método de pago. Igual que las categorías, los iniciales traducibles llevan [key]. */
data class PaymentMethod(
    val id: Long,
    val name: String,
    val key: String? = null,
)
