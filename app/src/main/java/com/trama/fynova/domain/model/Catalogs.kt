package com.trama.fynova.domain.model

/** Categoría de suscripciones. [colorArgb] es un color ARGB empaquetado (0xAARRGGBB). */
data class Category(
    val id: Long,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean = false,
)

data class PaymentMethod(
    val id: Long,
    val name: String,
)
