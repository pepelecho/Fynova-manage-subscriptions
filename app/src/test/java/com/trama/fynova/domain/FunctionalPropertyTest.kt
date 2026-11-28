package com.trama.fynova.domain

import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.core.util.MoneyParser
import com.trama.fynova.data.backup.BackupFile
import com.trama.fynova.data.backup.BackupJson
import com.trama.fynova.data.backup.BackupSubscription
import com.trama.fynova.domain.calc.AxisScale
import com.trama.fynova.domain.calc.CalendarGrid
import com.trama.fynova.domain.calc.CategoryShares
import com.trama.fynova.domain.calc.ChargeScheduler
import com.trama.fynova.domain.calc.RecurrenceCalculator
import com.trama.fynova.domain.calc.SpendingCalculator
import com.trama.fynova.domain.model.AppSettings
import com.trama.fynova.domain.model.BillingPeriod
import com.trama.fynova.domain.model.PeriodUnit
import com.trama.fynova.domain.model.Prepayment
import com.trama.fynova.domain.model.PricePoint
import com.trama.fynova.domain.model.StatusChange
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.model.SubscriptionStatus
import com.trama.fynova.domain.model.ThemeMode
import com.trama.fynova.domain.usecase.ReminderPlanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.util.Locale
import kotlin.random.Random

/**
 * Pruebas de funcionamiento y lógica con entradas aleatorias (con semilla fija, así que son repetibles): cada función se
 * comprueba contra una propiedad que debe cumplirse siempre, no contra un ejemplo escogido a mano.
 */
class FunctionalPropertyTest {
    private fun randomDate(rnd: Random, from: LocalDate = LocalDate.of(2023, 1, 1), days: Int = 1500) = from.plusDays(rnd.nextLong(0, days.toLong()))

    private fun randomPeriod(rnd: Random) = BillingPeriod(PeriodUnit.entries[rnd.nextInt(PeriodUnit.entries.size)], rnd.nextInt(1, 5))

    private fun randomSub(rnd: Random, id: Long = 1): Subscription {
        val start = randomDate(rnd)
        val period = randomPeriod(rnd)
        val prices = listOf(PricePoint(start, rnd.nextLong(1, 100_000_000_000L))) +
            List(rnd.nextInt(0, 3)) { PricePoint(start.plusDays(rnd.nextLong(1, 800)), rnd.nextLong(1, 5_000_000)) }
        val statuses = List(rnd.nextInt(0, 3)) {
            StatusChange(start.plusDays(rnd.nextLong(1, 900)), SubscriptionStatus.entries[rnd.nextInt(3)])
        }
        val prepayments = List(rnd.nextInt(0, 3)) {
            val first = start.plusDays(rnd.nextLong(1, 600))
            Prepayment(first.minusDays(rnd.nextLong(0, 20)), first, first.plusDays(rnd.nextLong(0, 200)), rnd.nextLong(0, 1_000_000))
        }
        return Subscription(
            id = id, name = "S$id", categoryId = null, startDate = start, period = period, priceHistory = prices,
            statusHistory = statuses, provider = if (rnd.nextBoolean()) null else "Prov \"x\" ñ ü 😀", notes = "línea 1\nlínea 2\t;,",
            reminderEnabled = rnd.nextBoolean(), endDate = if (rnd.nextInt(4) == 0) start.plusDays(rnd.nextLong(0, 1500)) else null,
            paidThrough = prepayments.maxOfOrNull { it.lastCharge }, prepayments = prepayments,
        )
    }

    // --- Recurrencia ---

    @Test fun recurrenceKeepsTheAnchorDayAndIsStrictlyIncreasing() {
        val rnd = Random(1)
        repeat(2000) {
            val start = randomDate(rnd)
            val period = randomPeriod(rnd)
            val from = start.plusDays(rnd.nextLong(-30, 1200))
            val to = from.plusDays(rnd.nextLong(0, 1500))
            val dates = RecurrenceCalculator.occurrencesBetween(start, period, from, to)
            val ctx = "start=$start period=$period from=$from to=$to"
            assertTrue("fuera de rango $ctx", dates.all { it >= from && it <= to && it >= start })
            assertTrue("no estrictamente creciente $ctx", dates.zipWithNext().all { (a, b) -> a < b })
            // Cada cobro es exactamente «inicio + n periodos» (el 31 de enero da 28 de febrero y vuelve al 31 de marzo)
            val brute = (0L..4000L).map { RecurrenceCalculator.occurrence(start, period, it) }.filter { it >= from && it <= to }
            assertEquals("distinto de la fuerza bruta $ctx", brute, dates)
            if (period.unit == PeriodUnit.MONTH || period.unit == PeriodUnit.YEAR) {
                assertTrue("día ancla perdido $ctx", dates.all { it.dayOfMonth == minOf(start.dayOfMonth, it.lengthOfMonth()) })
            }
        }
    }

    @Test fun splittingARangeNeverLosesOrRepeatsACharge() {
        val rnd = Random(2)
        repeat(1000) {
            val sub = randomSub(rnd)
            val a = sub.startDate.plusDays(rnd.nextLong(-10, 300))
            val c = a.plusDays(rnd.nextLong(2, 900))
            val b = a.plusDays(rnd.nextLong(0, (c.toEpochDay() - a.toEpochDay() - 1)))
            val whole = ChargeScheduler.chargesBetween(sub, a, c)
            val parts = ChargeScheduler.chargesBetween(sub, a, b) + ChargeScheduler.chargesBetween(sub, b.plusDays(1), c)
            assertEquals("al partir el rango $a..$b..$c de $sub", whole, parts)
        }
    }

    @Test fun nextChargeIsTheFirstChargeOfTheRange() {
        val rnd = Random(3)
        repeat(1000) {
            val sub = randomSub(rnd)
            val day = sub.startDate.plusDays(rnd.nextLong(-20, 700))
            val next = ChargeScheduler.nextCharge(sub, day)
            val first = ChargeScheduler.chargesBetween(sub, day, day.plusYears(5)).firstOrNull()
            assertEquals("próximo cobro de $sub desde $day", first, next)
        }
    }

    // --- Dinero: formato y lectura ---

    @Test fun amountsSurviveTextAndFormattingWhateverTheSize() {
        val rnd = Random(4)
        repeat(3000) {
            val currency = listOf("EUR", "USD", "GBP", "JPY")[rnd.nextInt(4)]
            val digits = if (currency == "JPY") 0 else 2
            val minor = when (rnd.nextInt(3)) { 0 -> rnd.nextLong(1, 1000); 1 -> rnd.nextLong(1, 10_000_000); else -> rnd.nextLong(1, if (digits == 0) 999_999_999L else 99_999_999_999L) } // el campo admite hasta 9 cifras enteras
            // El texto del campo se vuelve a leer igual (también con cifras como 12.000,58)
            assertEquals("$minor $currency", minor, MoneyParser.parse(MoneyParser.toInputText(minor, currency), currency))
            // El importe formateado conserva todas las cifras, en cualquier idioma
            listOf(Locale.US, Locale.GERMANY, Locale.FRANCE, Locale("es", "ES"), Locale.ITALY, Locale("pt", "PT")).forEach { locale ->
                val text = MoneyFormatter.format(minor, currency, locale)
                assertEquals("$minor $currency $locale -> $text", minor.toString().padStart(digits + 1, '0'), text.filter { it.isDigit() }.trimStart('0').padStart(digits + 1, '0'))
                assertTrue("sin saltos de línea: $text", '\n' !in text)
            }
        }
    }

    // --- Gráficos y reparto ---

    @Test fun chartAxisAlwaysContainsTheLargestBarWithFewTicks() {
        val rnd = Random(5)
        repeat(3000) {
            val unit = listOf(1L, 100L)[rnd.nextInt(2)]
            val max = when (rnd.nextInt(3)) { 0 -> rnd.nextLong(1, 500); 1 -> rnd.nextLong(1, 5_000_000); else -> rnd.nextLong(1, 99_999_999_999L) }
            val scale = AxisScale.forMax(max, unit)
            assertTrue("el eje $scale no llega a $max", scale.topMinor >= max)
            assertTrue("demasiadas marcas ${scale.ticks.size} para $max", scale.ticks.size in 2..12)
            assertTrue(scale.stepMinor >= unit)
        }
    }

    @Test fun categorySharesAlwaysAddUpTo100() {
        val rnd = Random(6)
        repeat(3000) {
            val amounts = List(rnd.nextInt(1, 9)) { rnd.nextLong(0, 1_000_000_000) }
            val shares = CategoryShares.percentages(amounts)
            if (amounts.sum() > 0) assertEquals("$amounts -> $shares", 100, shares.sum()) else assertEquals(0, shares.sum())
            assertTrue(shares.all { it in 0..100 })
        }
    }

    @Test fun monthGridShowsEveryDayOnceInSevenDayRows() {
        val rnd = Random(7)
        repeat(600) {
            val month = YearMonth.of(2020, 1).plusMonths(rnd.nextLong(0, 120))
            val first = DayOfWeek.entries[rnd.nextInt(7)]
            val weeks = CalendarGrid.weeks(month, first)
            assertTrue(weeks.all { it.size == 7 })
            assertEquals((1..month.lengthOfMonth()).map { month.atDay(it) }, weeks.flatten().filterNotNull())
            assertEquals(first.value.let { CalendarGrid.weekOrder(first).first().value }, first.value)
        }
    }

    @Test fun annualAndMonthlyNormalizedFiguresAgree() {
        val rnd = Random(8)
        repeat(1500) {
            val subs = List(rnd.nextInt(1, 6)) { randomSub(rnd, it + 1L) }
            val on = randomDate(rnd, LocalDate.of(2024, 1, 1), 1200)
            val monthly = SpendingCalculator.monthlyNormalized(subs, on)
            val annual = SpendingCalculator.annualNormalized(subs, on)
            assertTrue("anual $annual vs 12 × mensual $monthly", kotlin.math.abs(annual - 12 * monthly) <= 6L * subs.size)
        }
    }

    // --- Avisos ---

    @Test fun remindersOnlyForRealUnpaidChargesInsideTheLeadWindow() {
        val rnd = Random(9)
        repeat(1500) {
            val subs = List(rnd.nextInt(1, 5)) { randomSub(rnd, it + 1L) }
            val now = LocalDateTime.of(randomDate(rnd, LocalDate.of(2024, 1, 1), 1200), java.time.LocalTime.of(rnd.nextInt(24), rnd.nextInt(60)))
            val lead = rnd.nextInt(0, 15)
            val minutes = rnd.nextInt(0, 24 * 60)
            val due = ReminderPlanner.due(subs, now, minutes, lead)
            val byId = subs.associateBy { it.id }
            due.forEach { r ->
                val sub = byId.getValue(r.subscriptionId)
                val ctx = "$r now=$now lead=$lead $sub"
                assertTrue("desactivada $ctx", sub.reminderEnabled)
                assertTrue("fuera de ventana $ctx", r.chargeDate >= now.toLocalDate() && r.chargeDate <= now.toLocalDate().plusDays(lead.toLong()))
                assertTrue("el cobro no existe $ctx", ChargeScheduler.chargesBetween(sub, r.chargeDate, r.chargeDate).isNotEmpty())
                assertTrue("ya pagado $ctx", !sub.isPrepaid(r.chargeDate))
            }
            assertEquals("claves repetidas", due.size, due.map { it.key }.toSet().size)
            val delivered = due.take(due.size / 2).map { it.key }.toSet()
            assertEquals(due.filter { it.key !in delivered }, ReminderPlanner.pending(subs, now, minutes, lead, delivered))
        }
    }

    // --- Copia de seguridad ---

    @Test fun backupRestoresEverySubscriptionExactly() {
        val rnd = Random(10)
        repeat(300) {
            val subs = List(rnd.nextInt(0, 5)) { BackupSubscription(randomSub(rnd, it + 1L).copy(id = 0), /* la copia no guarda los ids: se asignan al importar */ if (rnd.nextBoolean()) null else ByteArray(rnd.nextInt(0, 40)) { rnd.nextInt(256).toByte() }) }
            val file = BackupFile(
                version = BackupJson.CURRENT_VERSION,
                exportedAt = LocalDateTime.of(2026, 11, 18, 22, 0, 5),
                settings = AppSettings(ThemeMode.entries[rnd.nextInt(ThemeMode.entries.size)], null, "EUR", DayOfWeek.entries[rnd.nextInt(7)], rnd.nextBoolean(), rnd.nextInt(0, 15)),
                categories = emptyList(), paymentMethods = emptyList(), subscriptions = subs,
            )
            assertEquals(file, BackupJson.decode(BackupJson.encode(file)))
        }
    }
}
