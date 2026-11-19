package com.trama.fynova.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trama.fynova.R
import com.trama.fynova.core.designsystem.components.FynovaCard
import com.trama.fynova.core.designsystem.components.FynovaHeader
import com.trama.fynova.core.designsystem.components.HeaderIconButton
import com.trama.fynova.core.designsystem.icons.FynovaIcons

/** Programa de terceros incluido en la app. Los nombres propios y licencias no se traducen. */
private data class Component(val name: String, val licence: String, val holder: String)

private const val APACHE = "Apache License 2.0"
private const val BSD = "BSD 3-Clause"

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
)

@Composable
fun LicensesRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val apache = remember { context.resources.openRawResource(R.raw.license_apache_2_0).bufferedReader().use { it.readText().trim() } }
    val bsd = remember { context.resources.openRawResource(R.raw.license_bsd_3_protobuf).bufferedReader().use { it.readText().trim() } }
    Column(Modifier.fillMaxSize().testTag("licenses_screen")) {
        FynovaHeader(
            title = stringResource(R.string.licenses_title),
            leading = { HeaderIconButton(FynovaIcons.Back, stringResource(R.string.cd_back), onClick = onBack) },
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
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
        }
    }
}

@Composable
private fun LicenseText(name: String, text: String) {
    FynovaCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodySmall)
        }
    }
}
