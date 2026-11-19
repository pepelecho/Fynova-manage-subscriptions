package com.trama.fynova.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.contentWidth
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

/** Programa de terceros incluido en la app. Los nombres propios y licencias no se traducen. */
private data class Component(val name: String, val licence: String, val holder: String)

private const val APACHE = "Apache License 2.0"
private const val BSD = "BSD 3-Clause"
private const val ISC = "ISC License (Lucide)"

// Dependencias que se empaquetan en la app (releaseRuntimeClasspath). Mantener al actualizar librerías.
private val components = listOf(
    Component("AndroidX (Activity, AppCompat, Compose, Core, DataStore, Lifecycle, Navigation, Room, WorkManager…)", APACHE, "The Android Open Source Project"),
    Component("Material Design 3 for Compose", APACHE, "The Android Open Source Project"),
    Component("Kotlin standard library", APACHE, "JetBrains s.r.o. and Kotlin contributors"),
    Component("kotlinx.coroutines", APACHE, "JetBrains s.r.o. and contributors"),
    Component("kotlinx.serialization", APACHE, "JetBrains s.r.o. and contributors"),
    Component("JetBrains Annotations", APACHE, "JetBrains s.r.o."),
    Component("Okio", APACHE, "Square, Inc."),
    Component("Guava ListenableFuture", APACHE, "Google LLC"),
    Component("JSpecify", APACHE, "JSpecify authors"),
    Component("Protocol Buffers (lite)", BSD, "Google Inc."),
    Component("Lucide icons (category icons; some derived from Feather, MIT)", "ISC", "Lucide Icons and Contributors; Cole Bemis (Feather)"),
)

@Composable
fun LicensesRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val apache = remember { context.resources.openRawResource(R.raw.license_apache_2_0).bufferedReader().use { it.readText().trim() } }
    val bsd = remember { context.resources.openRawResource(R.raw.license_bsd_3_protobuf).bufferedReader().use { it.readText().trim() } }
    val lucide = remember { context.resources.openRawResource(R.raw.license_lucide).bufferedReader().use { it.readText().trim() } }
    Column(Modifier.fillMaxSize().testTag("licenses_screen"), horizontalAlignment = Alignment.CenterHorizontally) {
        FynovaHeader(
            title = stringResource(R.string.licenses_header),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
        )
        Column(
            Modifier.weight(1f).contentWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(R.string.licenses_intro), style = MaterialTheme.typography.bodyMedium)
            FynovaCard {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    components.forEachIndexed { index, c ->
                        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium)
                            Text("${c.licence} · ${c.holder}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Text(stringResource(R.string.licenses_texts_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
            LicenseText(APACHE, apache)
            LicenseText(BSD, bsd)
            LicenseText(ISC, lucide)
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

/** Un párrafo del texto de una licencia: los encabezados cortos («1. Definitions.») se marcan en negrita. */
private data class LicensePart(val text: String, val heading: Boolean)

/**
 * Los textos oficiales vienen con saltos de línea a 70-80 columnas y sangrías pensados para un archivo de texto,
 * que en el móvil se ven cortados. Se unen las líneas de cada párrafo y se quitan sangrías y el apéndice
 * («cómo aplicar la licencia»), que no forma parte de las condiciones.
 */
private fun parseLicense(raw: String): List<LicensePart> {
    val body = raw.substringBefore("END OF TERMS AND CONDITIONS")
    return body.split(Regex("""\n\s*\n"""))
        .map { it.replace(Regex("""\s+"""), " ").trim() }
        .filter { it.isNotEmpty() && !it.startsWith("Apache License Version") }
        .map { p ->
            val text = if (p.startsWith("* ")) "• " + p.removePrefix("* ") else p
            val heading = text.length <= 70 && (Regex("""^\d+\. """).containsMatchIn(text) || text == text.uppercase())
            LicensePart(text, heading)
        }
}

@Composable
private fun LicenseText(name: String, raw: String) {
    val parts = remember(raw) { parseLicense(raw) }
    FynovaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            parts.forEach { part ->
                Text(
                    part.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    fontWeight = if (part.heading) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (part.heading) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (part.heading) Modifier.padding(top = 6.dp) else Modifier,
                )
            }
        }
    }
}
