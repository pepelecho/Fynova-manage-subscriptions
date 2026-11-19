package com.trama.fynova

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule

/**
 * Espera a que la interfaz de la actividad exista. Justo tras instalar o entre pruebas la actividad a veces aún está
 * arrancando y Compose responde «No compose hierarchies found»; esperar aquí evita ese fallo intermitente de las pruebas.
 */
fun ComposeTestRule.waitForUi() {
    waitUntil(15_000) { runCatching { onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false) }
}
