package com.trama.fynova.feature.subscriptions

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.FynovaTheme
import com.trama.fynova.core.designsystem.components.SubscriptionAvatar
import com.trama.fynova.core.designsystem.icons.FynovaIcons
import com.trama.fynova.core.util.DateFormats
import com.trama.fynova.core.util.MoneyFormatter
import com.trama.fynova.domain.model.Subscription
import com.trama.fynova.domain.usecase.Coverage
import com.trama.fynova.domain.usecase.CoverageEditor
import com.trama.fynova.domain.usecase.PrepaymentPlanner
import java.time.LocalDate

private val QuickMonths = listOf(1, 3, 6, 12)

/**
 * «Marcar como pagado»: se eligen los meses ya pagados (con − / + o atajos) y, antes de confirmar, se ve exactamente qué
 * cobros se marcan, hasta qué fecha y por cuánto. Los cobros marcados dejan de avisar y cuentan como «Pagado».
 */
@Composable
fun PrepaymentDialog(
    sub: Subscription,
    today: LocalDate,
    currencyCode: String,
    /** Si hay cobros ya pagados por adelantado, el diálogo edita esa cobertura (arranca con sus meses y permite ampliar, acortar o quitar). */
    coverage: Coverage?,
    onConfirm: (months: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val editing = coverage != null
    val minMonths = if (editing) 0 else 1
    val currentMonths = remember(sub, coverage) { coverage?.let { CoverageEditor.monthsFor(sub, it) } }
    var months by remember { mutableIntStateOf(currentMonths ?: 1) }
    val plan = remember(sub, today, months) { if (editing) null else PrepaymentPlanner.plan(sub, today, months) }
    val preview = remember(sub, today, months) { if (editing) CoverageEditor.preview(sub, today, months) else null }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(26.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth().testTag("prepay_dialog")) {
            Column(
                Modifier.padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SubscriptionAvatar(sub.name, sub.logoUri, size = 52.dp)
                Text(stringResource(if (editing) R.string.detail_edit_payment else R.string.prepay_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Text(
                    stringResource(if (editing) R.string.prepay_question_edit else R.string.prepay_question, sub.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = FynovaTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )

                // Selector de meses: − [ 3 meses ] +
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    StepButton(FynovaIcons.Minus, stringResource(R.string.prepay_less), enabled = months > minMonths, tag = "prepay_minus") { months-- }
                    Text(
                        pluralStringResource(R.plurals.prepay_months, months, months),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).testTag("prepay_months"),
                    )
                    StepButton(FynovaIcons.Add, stringResource(R.string.prepay_more), enabled = months < PrepaymentPlanner.MAX_MONTHS, tag = "prepay_plus") { months++ }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickMonths.forEach { m ->
                        val selected = m == months
                        Box(
                            Modifier
                                .size(width = 52.dp, height = 40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) MaterialTheme.colorScheme.primary else FynovaTheme.colors.accentContainer)
                                .clickable { months = m }
                                .semantics { role = Role.Button }
                                .testTag("prepay_quick_$m"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$m",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Resumen de lo que se marcará
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(FynovaTheme.colors.accentContainer).padding(16.dp).semantics(mergeDescendants = true) {}.testTag("prepay_summary"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (preview != null) {
                        // Edición: qué queda cubierto y cuánto dinero cambia (se paga hoy o se quita de un pago anterior)
                        if (preview.removesAll) {
                            Text(stringResource(R.string.prepay_remove_all), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        } else {
                            Text(pluralStringResource(R.plurals.prepay_charges, preview.charges, preview.charges), style = MaterialTheme.typography.titleMedium)
                            if (preview.first != null && preview.last != null) {
                                Text(
                                    if (preview.first == preview.last) DateFormats.short(preview.last) else "${DateFormats.short(preview.first)} → ${DateFormats.short(preview.last)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = FynovaTheme.colors.textSecondary,
                                )
                            }
                        }
                        val change = preview.changeMinor
                        Text(
                            when {
                                change > 0 -> stringResource(R.string.prepay_pay_today, MoneyFormatter.format(change, currencyCode))
                                change < 0 -> stringResource(R.string.prepay_removed_amount, MoneyFormatter.format(-change, currencyCode))
                                else -> stringResource(R.string.prepay_no_change)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                    } else if (plan == null) {
                        Text(stringResource(R.string.prepay_none), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                    } else {
                        Text(pluralStringResource(R.plurals.prepay_charges, plan.charges.size, plan.charges.size), style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (plan.charges.size == 1) DateFormats.short(plan.first) else "${DateFormats.short(plan.first)} → ${DateFormats.short(plan.paidThrough)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FynovaTheme.colors.textSecondary,
                        )
                        Text(
                            stringResource(R.string.prepay_total, MoneyFormatter.format(plan.totalMinor, currencyCode)),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Button(
                    onClick = { onConfirm(months) },
                    enabled = if (editing) months != currentMonths else plan != null,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("prepay_confirm"),
                ) { Text(stringResource(if (editing) R.string.prepay_save else R.string.prepay_confirm)) }
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("prepay_cancel")) { Text(stringResource(R.string.date_picker_cancel)) }
            }
        }
    }
}

@Composable
private fun StepButton(icon: ImageVector, description: String, enabled: Boolean, tag: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) FynovaTheme.colors.accentContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { contentDescription = description; role = Role.Button }
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), modifier = Modifier.size(22.dp))
    }
}
