package com.trama.fynova.domain.model

import java.time.LocalDate

/** Un cobro concreto calculado a partir de una suscripción (nunca se almacena). */
data class Charge(val subscriptionId: Long, val date: LocalDate, val amountMinor: Long)
