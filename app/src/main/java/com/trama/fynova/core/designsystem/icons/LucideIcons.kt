package com.trama.fynova.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Iconos de categorÃ­as de Lucide (https://lucide.dev, licencia ISC; algunos derivados de Feather, MIT).
 * Archivo GENERADO a partir de los SVG de lucide-static 1.76.0: no editar a mano. Las licencias van en la pantalla
 * Â«Licencias de cÃ³digo abiertoÂ» (res/raw/license_lucide.txt). Mismo estilo que FynovaIcons: trazo de 2 px y extremos redondeados.
 */
object LucideIcons {
    private fun lucide(path: String): ImageVector = ImageVector.Builder("Lucide", 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    ).build()

    /** Datos de trazado por nombre de icono de Lucide. */
    private val paths: Map<String, String> = mapOf(
        "apple" to "M12 6.528 V3 a1 1 0 0 1 1 -1 h0 M18.237 21 A15 15 0 0 0 22 11 a6 6 0 0 0 -10 -4.472 A6 6 0 0 0 2 11 a15.1 15.1 0 0 0 3.763 10 3 3 0 0 0 3.648 .648 5.5 5.5 0 0 1 5.178 0 A3 3 0 0 0 18.237 21",
        "app-window" to "M4 4H20A2 2 0 0 1 22 6V18A2 2 0 0 1 20 20H4A2 2 0 0 1 2 18V6A2 2 0 0 1 4 4z M10 4 v4 M2 8 h20 M6 4 v4",
        "award" to "M15.477 12.89 l 1.515 8.526 a.5 .5 0 0 1 -.81 .47 l-3.58 -2.687 a1 1 0 0 0 -1.197 0 l-3.586 2.686 a.5 .5 0 0 1 -.81 -.469 l1.514 -8.526 M6 8a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z",
        "bed-double" to "M2 20 v-8 a2 2 0 0 1 2 -2 h16 a2 2 0 0 1 2 2 v8 M4 10 V6 a2 2 0 0 1 2 -2 h12 a2 2 0 0 1 2 2 v4 M12 4 v6 M2 18 h20",
        "bell-ring" to "M10.268 21 a2 2 0 0 0 3.464 0 M22 8 c0 -2.3 -.8 -4.3 -2 -6 M3.262 15.326 A1 1 0 0 0 4 17 h16 a1 1 0 0 0 .74 -1.673 C19.41 13.956 18 12.499 18 8 A6 6 0 0 0 6 8 c0 4.499 -1.411 5.956 -2.738 7.326 M4 2 C2.8 3.7 2 5.7 2 8",
        "bike" to "M15 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z M2 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z M14 5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M12 17.5 V14 l-3 -3 4 -3 2 3 h2",
        "book-open" to "M12 5 v16 M20.001 19 A2 2 0 0 0 22 17 V5 a2 2 0 0 0 -1.999 -2 L16 3.002 A5 5 0 0 0 12 5 a5 5 0 0 0 -4 -2 H4 a2 2 0 0 0 -2 2 v12 a2 2 0 0 0 1.999 2 H8 a5 5 0 0 1 4 2 5 5 0 0 1 4 -2 z",
        "bot" to "M12 8 V4 H8 M6 8H18A2 2 0 0 1 20 10V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V10A2 2 0 0 1 6 8z M2 14 h2 M20 14 h2 M15 13 v2 M9 13 v2",
        "brain" to "M12 18 V5 M15 13 a4.17 4.17 0 0 1 -3 -4 4.17 4.17 0 0 1 -3 4 M17.707 6.294 A3 3 0 1 0 12 5 a3 3 0 1 0 -5.707 1.294 M17.996 5.125 a4 4 0 0 1 2.526 5.77 M18 18 a4 4 0 0 0 2 -7.465 M19.967 17.482 a4 4 0 1 1 -7.967 .517 4 4 0 1 1 -7.967 -.517 M6 18 a4 4 0 0 1 -2 -7.465 M6.004 5.125 a4 4 0 0 0 -2.526 5.77",
        "briefcase" to "M16 20 V4 a2 2 0 0 0 -2 -2 h-4 a2 2 0 0 0 -2 2 v16 M4 6H20A2 2 0 0 1 22 8V18A2 2 0 0 1 20 20H4A2 2 0 0 1 2 18V8A2 2 0 0 1 4 6z",
        "building-2" to "M10 12 h4 M10 8 h4 M14 21 v-3 a2 2 0 0 0 -4 0 v3 M6 10 H4 a2 2 0 0 0 -2 2 v7 a2 2 0 0 0 2 2 h16 a2 2 0 0 0 2 -2 V9 a2 2 0 0 0 -2 -2 h-2 M6 21 V5 a2 2 0 0 1 2 -2 h8 a2 2 0 0 1 2 2 v16",
        "bus" to "M8 6 v6 M15 6 v6 M2 12 h19.6 M18 18 h3 s.5 -1.7 .8 -2.8 c.1 -.4 .2 -.8 .2 -1.2 0 -.4 -.1 -.8 -.2 -1.2 l-1.4 -5 C20.1 6.8 19.1 6 18 6 H4 a2 2 0 0 0 -2 2 v10 h3 M5 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M9 18 h5 M14 18a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "calculator" to "M6 2H18A2 2 0 0 1 20 4V20A2 2 0 0 1 18 22H6A2 2 0 0 1 4 20V4A2 2 0 0 1 6 2z M8 6L16 6 M16 14L16 18 M16 10 h.01 M12 10 h.01 M8 10 h.01 M12 14 h.01 M8 14 h.01 M12 18 h.01 M8 18 h.01",
        "calendar-clock" to "M16 14 v2.2 l1.6 1 M16 2 v3 M21 7.338 V5 a2 2 0 0 0 -2 -2 H5 a2 2 0 0 0 -2 2 v14 a2 2 0 0 0 2 2 h2.338 M3 9 h5.859 M8 2 v3 M10 16a6 6 0 1 0 12 0a6 6 0 1 0 -12 0z",
        "car" to "M19 17 h2 c.6 0 1 -.4 1 -1 v-3 c0 -.9 -.7 -1.7 -1.5 -1.9 C18.7 10.6 16 10 16 10 s-1.3 -1.4 -2.2 -2.3 c-.5 -.4 -1.1 -.7 -1.8 -.7 H5 c-.6 0 -1.1 .4 -1.4 .9 l-1.4 2.9 A3.7 3.7 0 0 0 2 12 v4 c0 .6 .4 1 1 1 h2 M5 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M9 17 h6 M15 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "chef-hat" to "M10 11 v5 M14 11 v5 M6 12.65 c0 -.457 -.316 -.844 -.727 -1.041 A4 4 0 0 1 7.52 4.034 a1.53 1.53 0 0 0 1.367 -.547 4 4 0 0 1 6.225 0 1.53 1.53 0 0 0 1.367 .547 4 4 0 0 1 2.248 7.575 c-.411 .197 -.727 .584 -.727 1.04 V19 a2 2 0 0 1 -2 2 H8 a2 2 0 0 1 -2 -2 z M6 16 h12",
        "clapperboard" to "M12.296 3.464 l 3.02 3.956 M20.2 6 L 3 11 l-.9 -2.4 c-.3 -1.1 .3 -2.2 1.3 -2.5 l13.5 -4 c1.1 -.3 2.2 .3 2.5 1.3 z M3 11 h18 v8 a2 2 0 0 1 -2 2 H5 a2 2 0 0 1 -2 -2 z M6.18 5.276 l 3.1 3.899",
        "clock" to "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M12 6 v6 l4 2",
        "cloud" to "M17.5 19 H9 a7 7 0 1 1 6.71 -9 h1.79 a4.5 4.5 0 1 1 0 9 Z",
        "code" to "M16 18 l 6 -6 -6 -6 M8 6 l -6 6 6 6",
        "cpu" to "M12 20 v2 M12 2 v2 M17 20 v2 M17 2 v2 M2 12 h2 M2 17 h2 M2 7 h2 M20 12 h2 M20 17 h2 M20 7 h2 M7 20 v2 M7 2 v2 M6 4H18A2 2 0 0 1 20 6V18A2 2 0 0 1 18 20H6A2 2 0 0 1 4 18V6A2 2 0 0 1 6 4z M9 8H15A1 1 0 0 1 16 9V15A1 1 0 0 1 15 16H9A1 1 0 0 1 8 15V9A1 1 0 0 1 9 8z",
        "credit-card" to "M4 5H20A2 2 0 0 1 22 7V17A2 2 0 0 1 20 19H4A2 2 0 0 1 2 17V7A2 2 0 0 1 4 5z M2 10L22 10 M6 14 h2",
        "droplet" to "M12 22 a7 7 0 0 0 7 -7 c0 -2 -1 -3.9 -3 -5.5 s-3.5 -4 -4 -6.5 c-.5 2.5 -2 4.9 -4 6.5 C6 11.1 5 13 5 15 a7 7 0 0 0 7 7 z",
        "dumbbell" to "M17.596 12.768 a2 2 0 1 0 2.829 -2.829 l-1.768 -1.767 a2 2 0 0 0 2.828 -2.829 l-2.828 -2.828 a2 2 0 0 0 -2.829 2.828 l-1.767 -1.768 a2 2 0 1 0 -2.829 2.829 z M2.5 21.5 l 1.4 -1.4 M20.1 3.9 l 1.4 -1.4 M5.343 21.485 a2 2 0 1 0 2.829 -2.828 l1.767 1.768 a2 2 0 1 0 2.829 -2.829 l-6.364 -6.364 a2 2 0 1 0 -2.829 2.829 l1.768 1.767 a2 2 0 0 0 -2.828 2.829 z M9.6 14.4 l 4.8 -4.8",
        "file-spreadsheet" to "M6 22 a2 2 0 0 1 -2 -2 V4 a2 2 0 0 1 2 -2 h8 a2.4 2.4 0 0 1 1.704 .706 l3.588 3.588 A2.4 2.4 0 0 1 20 8 v12 a2 2 0 0 1 -2 2 z M14 2 v5 a1 1 0 0 0 1 1 h5 M8 13 h2 M14 13 h2 M8 17 h2 M14 17 h2",
        "flame" to "M12 3 q1 4 4 6.5 t3 5.5 a1 1 0 0 1 -14 0 5 5 0 0 1 1 -3 1 1 0 0 0 5 0 c0 -2 -1.5 -3 -1.5 -5 q0 -2 2.5 -4",
        "flower-2" to "M12 5 a3 3 0 1 1 3 3 m-3 -3 a3 3 0 1 0 -3 3 m3 -3 v1 M9 8 a3 3 0 1 0 3 3 M9 8 h1 m5 0 a3 3 0 1 1 -3 3 m3 -3 h-1 m-2 3 v-1 M10 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M12 10 v12 M12 22 c4.2 0 7 -1.667 7 -5 -4.2 0 -7 1.667 -7 5 Z M12 22 c-4.2 0 -7 -1.667 -7 -5 4.2 0 7 1.667 7 5 Z",
        "fuel" to "M14 13 h2 a2 2 0 0 1 2 2 v2 a2 2 0 0 0 4 0 v-6.998 a2 2 0 0 0 -.59 -1.42 L18 5 M14 21 V5 a2 2 0 0 0 -2 -2 H5 a2 2 0 0 0 -2 2 v16 M2 21 h13 M3 9 h11",
        "gamepad-2" to "M6 11L10 11 M8 9L8 13 M15 12L15.01 12 M18 10L18.01 10 M17.32 5 H6.68 a4 4 0 0 0 -3.978 3.59 c-.006 .052 -.01 .101 -.017 .152 C2.604 9.416 2 14.456 2 16 a3 3 0 0 0 3 3 c1 0 1.5 -.5 2 -1 l1.414 -1.414 A2 2 0 0 1 9.828 16 h4.344 a2 2 0 0 1 1.414 .586 L17 18 c.5 .5 1 1 2 1 a3 3 0 0 0 3 -3 c0 -1.545 -.604 -6.584 -.685 -7.258 -.007 -.05 -.011 -.1 -.017 -.151 A4 4 0 0 0 17.32 5 z",
        "globe" to "M2 12a10 10 0 1 0 20 0a10 10 0 1 0 -20 0z M12 2 a14.5 14.5 0 0 0 0 20 14.5 14.5 0 0 0 0 -20 M2 12 h20",
        "graduation-cap" to "M21.42 10.922 a1 1 0 0 0 -.019 -1.838 L12.83 5.18 a2 2 0 0 0 -1.66 0 L2.6 9.08 a1 1 0 0 0 0 1.832 l8.57 3.908 a2 2 0 0 0 1.66 0 z M22 10 v6 M6 12.5 V16 a6 3 0 0 0 12 0 v-3.5",
        "hand-coins" to "M11 15 h2 a2 2 0 1 0 0 -4 h-3 c-.6 0 -1.1 .2 -1.4 .6 L3 17 M7 21 l 1.6 -1.4 c.3 -.4 .8 -.6 1.4 -.6 h4 c1.1 0 2.1 -.4 2.8 -1.2 l4.6 -4.4 a2 2 0 0 0 -2.75 -2.91 l-4.2 3.9 M2 16 l 6 6 M13.1 9a2.9 2.9 0 1 0 5.8 0a2.9 2.9 0 1 0 -5.8 0z M3 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        "hand-helping" to "M11 12 h2 a2 2 0 1 0 0 -4 h-3 c-.6 0 -1.1 .2 -1.4 .6 L3 14 M7 18 l 1.6 -1.4 c.3 -.4 .8 -.6 1.4 -.6 h4 c1.1 0 2.1 -.4 2.8 -1.2 l4.6 -4.4 a2 2 0 0 0 -2.75 -2.91 l-4.2 3.9 M2 13 l 6 6",
        "heart" to "M2 9.5 a5.5 5.5 0 0 1 9.591 -3.676 .56 .56 0 0 0 .818 0 A5.49 5.49 0 0 1 22 9.5 c0 2.29 -1.5 4 -3 5.5 l-5.492 5.313 a2 2 0 0 1 -3 .019 L5 15 c-1.5 -1.5 -3 -3.2 -3 -5.5",
        "heart-pulse" to "M2 9.5 a5.5 5.5 0 0 1 9.591 -3.676 .56 .56 0 0 0 .818 0 A5.49 5.49 0 0 1 22 9.5 c0 2.29 -1.5 4 -3 5.5 l-5.492 5.313 a2 2 0 0 1 -3 .019 L5 15 c-1.5 -1.5 -3 -3.2 -3 -5.5 M3.22 13 H9.5 l.5 -1 2 4.5 2 -7 1.5 3.5 h5.27",
        "hospital" to "M12 7 v4 M14 21 v-3 a2 2 0 0 0 -4 0 v3 M14 9 h-4 M18 11 h2 a2 2 0 0 1 2 2 v6 a2 2 0 0 1 -2 2 H4 a2 2 0 0 1 -2 -2 v-9 a2 2 0 0 1 2 -2 h2 M18 21 V5 a2 2 0 0 0 -2 -2 H8 a2 2 0 0 0 -2 2 v16",
        "house" to "M15 21 v-8 a1 1 0 0 0 -1 -1 h-4 a1 1 0 0 0 -1 1 v8 M3 10 a2 2 0 0 1 .709 -1.528 l7 -6 a2 2 0 0 1 2.582 0 l7 6 A2 2 0 0 1 21 10 v9 a2 2 0 0 1 -2 2 H5 a2 2 0 0 1 -2 -2 z",
        "joystick" to "M21 17 a2 2 0 0 0 -2 -2 H5 a2 2 0 0 0 -2 2 v2 a2 2 0 0 0 2 2 h14 a2 2 0 0 0 2 -2 v-2 Z M6 15 v-2 M12 15 V9 M9 6a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        "key-round" to "M2.586 17.414 A2 2 0 0 0 2 18.828 V21 a1 1 0 0 0 1 1 h3 a1 1 0 0 0 1 -1 v-1 a1 1 0 0 1 1 -1 h1 a1 1 0 0 0 1 -1 v-1 a1 1 0 0 1 1 -1 h.172 a2 2 0 0 0 1.414 -.586 l.814 -.814 a6.5 6.5 0 1 0 -4 -4 z M16 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z",
        "landmark" to "M10 18 v-7 M11.119 2.205 a2 2 0 0 1 1.762 0 l7.84 3.846 A.5 .5 0 0 1 20.5 7 h-17 a.5 .5 0 0 1 -.22 -.949 z M14 18 v-7 M18 18 v-7 M3 22 h18 M6 18 v-7",
        "languages" to "M5 8 l 6 6 M4 14 l 6 -6 2 -3 M2 5 h12 M7 2 h1 M22 22 l -5 -10 -5 10 M14 18 h6",
        "lock-keyhole" to "M11 16a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z M5 10H19A2 2 0 0 1 21 12V20A2 2 0 0 1 19 22H5A2 2 0 0 1 3 20V12A2 2 0 0 1 5 10z M7 10 V7 a5 5 0 0 1 10 0 v3",
        "luggage" to "M6 20 a2 2 0 0 1 -2 -2 V8 a2 2 0 0 1 2 -2 h12 a2 2 0 0 1 2 2 v10 a2 2 0 0 1 -2 2 M8 18 V4 a2 2 0 0 1 2 -2 h4 a2 2 0 0 1 2 2 v14 M10 20 h4 M14 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M6 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "map" to "M14.106 5.553 a2 2 0 0 0 1.788 0 l3.659 -1.83 A1 1 0 0 1 21 4.619 v12.764 a1 1 0 0 1 -.553 .894 l-4.553 2.277 a2 2 0 0 1 -1.788 0 l-4.212 -2.106 a2 2 0 0 0 -1.788 0 l-3.659 1.83 A1 1 0 0 1 3 19.381 V6.618 a1 1 0 0 1 .553 -.894 l4.553 -2.277 a2 2 0 0 1 1.788 0 z M15 5.764 v15 M9 3.236 v15",
        "medal" to "M7.21 15 L 2.66 7.14 a2 2 0 0 1 .13 -2.2 L4.4 2.8 A2 2 0 0 1 6 2 h12 a2 2 0 0 1 1.6 .8 l1.6 2.14 a2 2 0 0 1 .14 2.2 L16.79 15 M11 12 L 5.12 2.2 M13 12 l 5.88 -9.8 M8 7 h8 M7 17a5 5 0 1 0 10 0a5 5 0 1 0 -10 0z M12 18 v-2 h-.5",
        "monitor-play" to "M15.033 9.44 a.647 .647 0 0 1 0 1.12 l-4.065 2.352 a.645 .645 0 0 1 -.968 -.56 V7.648 a.645 .645 0 0 1 .967 -.56 z M12 17 v4 M8 21 h8 M4 3H20A2 2 0 0 1 22 5V15A2 2 0 0 1 20 17H4A2 2 0 0 1 2 15V5A2 2 0 0 1 4 3z",
        "music" to "M21 16 V3 a1 1 0 0 0 -1.28 -.96 l-10 2.917 a1 1 0 0 0 -.72 .96 V19 M15 16a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z M3 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        "newspaper" to "M15 18 h-5 M18 14 h-8 M4 22 h16 a2 2 0 0 0 2 -2 V4 a2 2 0 0 0 -2 -2 H8 a2 2 0 0 0 -2 2 v16 a2 2 0 0 1 -4 0 v-9 a2 2 0 0 1 2 -2 h2 M11 6H17A1 1 0 0 1 18 7V9A1 1 0 0 1 17 10H11A1 1 0 0 1 10 9V7A1 1 0 0 1 11 6z",
        "package" to "M11 21.73 a2 2 0 0 0 2 0 l7 -4 A2 2 0 0 0 21 16 V8 a2 2 0 0 0 -1 -1.73 l-7 -4 a2 2 0 0 0 -2 0 l-7 4 A2 2 0 0 0 3 8 v8 a2 2 0 0 0 1 1.73 z M12 22 V12 M3.29 7L12 12L20.71 7 M7.5 4.27 l 9 5.15",
        "palette" to "M12 22 a1 1 0 0 1 0 -20 10 9 0 0 1 10 9 5 5 0 0 1 -5 5 h-2.25 a1.75 1.75 0 0 0 -1.4 2.8 l.3 .4 a1.75 1.75 0 0 1 -1.4 2.8 z M13 6.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M17 10.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M6 12.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z M8 7.5a0.5 0.5 0 1 0 1 0a0.5 0.5 0 1 0 -1 0z",
        "paw-print" to "M9 4a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M16 8a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M18 16a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M9 10 a5 5 0 0 1 5 5 v3.5 a3.5 3.5 0 0 1 -6.84 1.045 Q6.52 17.48 4.46 16.84 A3.5 3.5 0 0 1 5.5 10 Z",
        "phone" to "M13.832 16.568 a1 1 0 0 0 1.213 -.303 l.355 -.465 A2 2 0 0 1 17 15 h3 a2 2 0 0 1 2 2 v3 a2 2 0 0 1 -2 2 A18 18 0 0 1 2 4 a2 2 0 0 1 2 -2 h3 a2 2 0 0 1 2 2 v3 a2 2 0 0 1 -.8 1.6 l-.468 .351 a1 1 0 0 0 -.292 1.233 14 14 0 0 0 6.392 6.384",
        "pill" to "M10.5 20.5 l 10 -10 a4.95 4.95 0 1 0 -7 -7 l-10 10 a4.95 4.95 0 1 0 7 7 Z M8.5 8.5 l 7 7",
        "plane" to "M17.8 19.2 L 16 11 l3.5 -3.5 C21 6 21.5 4 21 3 c-1 -.5 -3 0 -4.5 1.5 L13 8 4.8 6.2 c-.5 -.1 -.9 .1 -1.1 .5 l-.3 .5 c-.2 .5 -.1 1 .3 1.3 L9 12 l-2 3 H4 l-1 1 3 2 2 3 1 -1 v-3 l3 -2 3.5 5.3 c.3 .4 .8 .5 1.3 .3 l.5 -.2 c.4 -.3 .6 -.7 .5 -1.2 z",
        "popcorn" to "M18 8 a2 2 0 0 0 0 -4 2 2 0 0 0 -4 0 2 2 0 0 0 -4 0 2 2 0 0 0 -4 0 2 2 0 0 0 0 4 M10 22 L 9 8 M14 22 l 1 -14 M20 8 c.5 0 .9 .4 .8 1 l-2.6 12 c-.1 .5 -.7 1 -1.2 1 H7 c-.6 0 -1.1 -.4 -1.2 -1 L3.2 9 c-.1 -.6 .3 -1 .8 -1 Z",
        "receipt" to "M12 17 V7 M16 8 h-6 a2 2 0 0 0 0 4 h4 a2 2 0 0 1 0 4 H8 M4 3 a1 1 0 0 1 1 -1 1.3 1.3 0 0 1 .7 .2 l.933 .6 a1.3 1.3 0 0 0 1.4 0 l.934 -.6 a1.3 1.3 0 0 1 1.4 0 l.933 .6 a1.3 1.3 0 0 0 1.4 0 l.933 -.6 a1.3 1.3 0 0 1 1.4 0 l.934 .6 a1.3 1.3 0 0 0 1.4 0 l.933 -.6 A1.3 1.3 0 0 1 19 2 a1 1 0 0 1 1 1 v18 a1 1 0 0 1 -1 1 1.3 1.3 0 0 1 -.7 -.2 l-.933 -.6 a1.3 1.3 0 0 0 -1.4 0 l-.934 .6 a1.3 1.3 0 0 1 -1.4 0 l-.933 -.6 a1.3 1.3 0 0 0 -1.4 0 l-.933 .6 a1.3 1.3 0 0 1 -1.4 0 l-.934 -.6 a1.3 1.3 0 0 0 -1.4 0 l-.933 .6 a1.3 1.3 0 0 1 -.7 .2 1 1 0 0 1 -1 -1 z",
        "repeat" to "M17 2 l 4 4 -4 4 M3 11 v-1 a4 4 0 0 1 4 -4 h14 M7 22 l -4 -4 4 -4 M21 13 v1 a4 4 0 0 1 -4 4 H3",
        "route" to "M9 5 h8.5 a1 1 0 0 1 0 7 h-11 a1 1 0 0 0 0 7 H15 M15 19a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z M3 5a3 3 0 1 0 6 0a3 3 0 1 0 -6 0z",
        "school" to "M14 21 v-3 a2 2 0 0 0 -4 0 v3 M18 4.933 V21 M4 6 l 7.106 -3.79 a2 2 0 0 1 1.788 0 L20 6 M6 11 l -3.52 2.147 a1 1 0 0 0 -.48 .854 V19 a2 2 0 0 0 2 2 h16 a2 2 0 0 0 2 -2 v-5 a1 1 0 0 0 -.48 -.853 L18 11 M6 4.933 V21 M10 9a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "send" to "M14.536 21.686 a.5 .5 0 0 0 .937 -.024 l6.5 -19 a.496 .496 0 0 0 -.635 -.635 l-19 6.5 a.5 .5 0 0 0 -.024 .937 l7.93 3.18 a2 2 0 0 1 1.112 1.11 z M21.854 2.147 l -10.94 10.939",
        "server" to "M4 2H20A2 2 0 0 1 22 4V8A2 2 0 0 1 20 10H4A2 2 0 0 1 2 8V4A2 2 0 0 1 4 2z M4 14H20A2 2 0 0 1 22 16V20A2 2 0 0 1 20 22H4A2 2 0 0 1 2 20V16A2 2 0 0 1 4 14z M6 6L6.01 6 M6 18L6.01 18",
        "shapes" to "M8.3 10 a.7 .7 0 0 1 -.626 -1.079 L11.4 3 a.7 .7 0 0 1 1.198 -.043 L16.3 8.9 a.7 .7 0 0 1 -.572 1.1 Z M4 14H9A1 1 0 0 1 10 15V20A1 1 0 0 1 9 21H4A1 1 0 0 1 3 20V15A1 1 0 0 1 4 14z M14 17.5a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z",
        "shield-check" to "M20 13 c0 5 -3.5 7.5 -7.66 8.95 a1 1 0 0 1 -.67 -.01 C7.5 20.5 4 18 4 13 V6 a1 1 0 0 1 1 -1 c2 0 4.5 -1.2 6.24 -2.72 a1.17 1.17 0 0 1 1.52 0 C14.51 3.81 17 5 19 5 a1 1 0 0 1 1 1 z M9 12 l 2 2 4 -4",
        "shirt" to "M20.38 3.46 L 16 2 a4 4 0 0 1 -8 0 L3.62 3.46 a2 2 0 0 0 -1.34 2.23 l.58 3.47 a1 1 0 0 0 .99 .84 H6 v10 c0 1.1 .9 2 2 2 h8 a2 2 0 0 0 2 -2 V10 h2.15 a1 1 0 0 0 .99 -.84 l.58 -3.47 a2 2 0 0 0 -1.34 -2.23 z",
        "shopping-basket" to "M15 11 l -1 9 M19 11 l -4 -7 M2 11 h20 M3.5 11 l 1.6 7.4 a2 2 0 0 0 2 1.6 h9.8 a2 2 0 0 0 2 -1.6 l1.7 -7.4 M4.5 15.5 h15 M5 11 l 4 -7 M9 11 l 1 9",
        "shopping-cart" to "M2.05 2.05 l 1.099 -.028 a1 1 0 0 1 1.008 .815 l2.69 14.347 A1 1 0 0 0 7.83 18 H18 M4.563 5 h16.435 a1 1 0 0 1 .981 1.204 l-1.026 6.226 A2 2 0 0 1 18.962 14 H6.25 M16 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z M6 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "smartphone" to "M7 2H17A2 2 0 0 1 19 4V20A2 2 0 0 1 17 22H7A2 2 0 0 1 5 20V4A2 2 0 0 1 7 2z M12 18 h.01",
        "sparkles" to "M11.017 2.814 a1 1 0 0 1 1.966 0 l1.051 5.558 a2 2 0 0 0 1.594 1.594 l5.558 1.051 a1 1 0 0 1 0 1.966 l-5.558 1.051 a2 2 0 0 0 -1.594 1.594 l-1.051 5.558 a1 1 0 0 1 -1.966 0 l-1.051 -5.558 a2 2 0 0 0 -1.594 -1.594 l-5.558 -1.051 a1 1 0 0 1 0 -1.966 l5.558 -1.051 a2 2 0 0 0 1.594 -1.594 z M20 2 v4 M22 4 h-4 M2 20a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "spray-can" to "M12 19 l 8 -3 M14 6 h-2 M18 8.172 V5 a1 1 0 0 0 -1 -1 h-2 a1 1 0 0 0 -1 1 v3.172 M20 11 l -8 3 M20 20 a2 2 0 0 1 -2 2 h-4 a2 2 0 0 1 -2 -2 v-9 a3 3 0 0 1 3 -3 h2 a3 3 0 0 1 3 3 z M4 10 h.01 M4 2 h.01 M4 6 h.01 M8 4 h.01 M8 8 h.01",
        "square-parking" to "M9 12 h4 a2 2 0 0 0 0 -4 H9.5 a.5 .5 0 0 0 -.5 .5 V16 M5 3H19A2 2 0 0 1 21 5V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V5A2 2 0 0 1 5 3z",
        "stethoscope" to "M11 2 v2 M5 2 v2 M5 3 H4 a2 2 0 0 0 -2 2 v4 a6 6 0 0 0 12 0 V5 a2 2 0 0 0 -2 -2 h-1 M8 15 a6 6 0 0 0 12 0 v-3 M18 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
        "ticket" to "M2 9 a3 3 0 0 1 0 6 v2 a2 2 0 0 0 2 2 h16 a2 2 0 0 0 2 -2 v-2 a3 3 0 0 1 0 -6 V7 a2 2 0 0 0 -2 -2 H4 a2 2 0 0 0 -2 2 Z M13 5 v2 M13 17 v2 M13 11 v2",
        "trending-up" to "M16 7 h6 v6 M22 7 l -8.5 8.5 -5 -5 L2 17",
        "tv" to "M17 2 l -5 5 -5 -5 M4 7H20A2 2 0 0 1 22 9V20A2 2 0 0 1 20 22H4A2 2 0 0 1 2 20V9A2 2 0 0 1 4 7z",
        "umbrella" to "M12 13 v7 a2 2 0 0 0 4 0 M12 2 v2 M20.992 13 a1 1 0 0 0 .97 -1.274 10.284 10.284 0 0 0 -19.923 0 A1 1 0 0 0 3 13 z",
        "users" to "M16 21 v-2 a4 4 0 0 0 -4 -4 H6 a4 4 0 0 0 -4 4 v2 M16 3.128 a4 4 0 0 1 0 7.744 M22 21 v-2 a4 4 0 0 0 -3 -3.87 M5 7a4 4 0 1 0 8 0a4 4 0 1 0 -8 0z",
        "utensils" to "M3 2 v7 c0 1.1 .9 2 2 2 h4 a2 2 0 0 0 2 -2 V2 M7 2 v20 M21 15 V2 a5 5 0 0 0 -5 5 v6 c0 1.1 .9 2 2 2 h3 Zm0 0 v7",
        "volume-2" to "M11 4.702 a.705 .705 0 0 0 -1.203 -.498 L6.413 7.587 A1.4 1.4 0 0 1 5.416 8 H3 a1 1 0 0 0 -1 1 v6 a1 1 0 0 0 1 1 h2.416 a1.4 1.4 0 0 1 .997 .413 l3.383 3.384 A.705 .705 0 0 0 11 19.298 z M16 9 a5 5 0 0 1 0 6 M19.364 18.364 a9 9 0 0 0 0 -12.728",
        "wallet" to "M19 7 V4 a1 1 0 0 0 -1 -1 H5 a2 2 0 0 0 0 4 h15 a1 1 0 0 1 1 1 v4 h-3 a2 2 0 0 0 0 4 h3 a1 1 0 0 0 1 -1 v-2 a1 1 0 0 0 -1 -1 M3 5 v14 a2 2 0 0 0 2 2 h15 a1 1 0 0 0 1 -1 v-4",
        "wifi" to "M12 20 h.01 M2 8.82 a15 15 0 0 1 20 0 M5 12.859 a10 10 0 0 1 14 0 M8.5 16.429 a5 5 0 0 1 7 0",
        "wrench" to "M14.7 6.3 a1 1 0 0 0 0 1.4 l1.6 1.6 a1 1 0 0 0 1.4 0 l3.106 -3.105 c.32 -.322 .863 -.22 .983 .218 a6 6 0 0 1 -8.259 7.057 l-7.91 7.91 a1 1 0 0 1 -2.999 -3 l7.91 -7.91 a6 6 0 0 1 7.057 -8.259 c.438 .12 .54 .662 .219 .984 z",
        "zap" to "M15.914 4 a1.5 1.5 0 0 0 -2.474 -1.561 l-9 9 A1.5 1.5 0 0 0 5.5 14 h4.002 a.5 .5 0 0 1 .471 .666 L8.086 20 a1.5 1.5 0 0 0 2.475 1.56 l9 -9 A1.5 1.5 0 0 0 18.5 10 h-3.997 a.5 .5 0 0 1 -.472 -.667 z",
    )

    /** Icono de Lucide que corresponde a cada clave de categorÃ­a (y a cada familia, con prefijo `fam_`). */
    private val names: Map<String, String> = mapOf(
        "electricity" to "zap",
        "water" to "droplet",
        "gas" to "flame",
        "internet" to "wifi",
        "mobile_phone" to "smartphone",
        "landline" to "phone",
        "rent_mortgage" to "house",
        "community_fees" to "building-2",
        "home_insurance" to "umbrella",
        "streaming" to "tv",
        "music_audio" to "music",
        "cinema_tv" to "clapperboard",
        "video_games" to "gamepad-2",
        "gaming_subscriptions" to "joystick",
        "books_audiobooks" to "book-open",
        "news_magazines" to "newspaper",
        "sports_entertainment" to "medal",
        "events_shows" to "ticket",
        "software_apps" to "app-window",
        "cloud_storage" to "cloud",
        "hosting" to "server",
        "domains_certificates" to "globe",
        "vpn_privacy" to "lock-keyhole",
        "antivirus_security" to "shield-check",
        "artificial_intelligence" to "bot",
        "development_services" to "code",
        "productivity_office" to "file-spreadsheet",
        "design_media" to "palette",
        "life_insurance" to "heart",
        "health_insurance" to "heart-pulse",
        "vehicle_insurance" to "car",
        "travel_insurance" to "luggage",
        "banking" to "landmark",
        "premium_cards" to "credit-card",
        "loans_credit" to "hand-coins",
        "investments" to "trending-up",
        "taxes_fees" to "receipt",
        "public_transport" to "bus",
        "fuel" to "fuel",
        "parking_garage" to "square-parking",
        "tolls" to "route",
        "leasing_renting" to "key-round",
        "vehicle_maintenance" to "wrench",
        "bikes_shared_mobility" to "bike",
        "gyms_sports_centers" to "dumbbell",
        "nutrition" to "apple",
        "mental_health" to "brain",
        "medical_services" to "stethoscope",
        "pharmacy" to "pill",
        "beauty_personal_care" to "sparkles",
        "clinics_treatments" to "hospital",
        "supermarkets" to "shopping-cart",
        "food_delivery" to "utensils",
        "restaurants_gastro_clubs" to "chef-hat",
        "subscription_boxes" to "package",
        "recurring_purchases" to "repeat",
        "pet_products" to "paw-print",
        "online_courses" to "monitor-play",
        "educational_platforms" to "school",
        "languages" to "languages",
        "professional_certifications" to "award",
        "tutoring" to "graduation-cap",
        "home_cleaning" to "spray-can",
        "gardening" to "flower-2",
        "laundry" to "shirt",
        "advisory_accounting" to "calculator",
        "professional_services" to "briefcase",
        "memberships_associations" to "users",
        "hotels_lodging" to "bed-double",
        "travel_tourism" to "plane",
        "fam_home_utilities" to "house",
        "fam_entertainment_leisure" to "popcorn",
        "fam_tech_software" to "cpu",
        "fam_finance_insurance" to "wallet",
        "fam_transport" to "car",
        "fam_health_wellness" to "heart-pulse",
        "fam_food_shopping" to "shopping-basket",
        "fam_education" to "graduation-cap",
        "fam_personal_services" to "hand-helping",
        "fam_travel_other" to "map",
        "fam_other" to "shapes",
        "generic" to "shapes",
        "ui_clock" to "clock",
        "ui_upcoming" to "calendar-clock",
        "ui_bell_ring" to "bell-ring",
        "ui_send" to "send",
        "ui_sound" to "volume-2",
    )

    private val cache = HashMap<String, ImageVector>()

    /** Icono de una categorÃ­a del catÃ¡logo por su clave; el genÃ©rico si no existe. */
    fun forKey(key: String?): ImageVector = byId(if (key != null && key in names) key else "generic")

    /** Icono de una familia (por la clave de la familia). */
    fun forFamily(familyKey: String): ImageVector = byId("fam_$familyKey")

    /** Claves con icono propio (para los tests). */
    val ids: Set<String> get() = names.keys

    @Synchronized private fun byId(id: String): ImageVector {
        val name = names.getValue(id)
        return cache.getOrPut(name) { lucide(paths.getValue(name)) }
    }
}
