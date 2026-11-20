package com.trama.fynova.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.trama.fynova.FynovaApp

/** Ejecuta [scrollToTop] cuando el usuario vuelve a pulsar la pestaña [route] estando ya en ella (como en la mayoría de apps). */
@Composable
fun ScrollToTopOnTabReselect(route: String, scrollToTop: suspend () -> Unit) {
    val container = (LocalContext.current.applicationContext as FynovaApp).container
    LaunchedEffect(route) {
        container.tabReselected.collect { if (it == route) scrollToTop() }
    }
}
