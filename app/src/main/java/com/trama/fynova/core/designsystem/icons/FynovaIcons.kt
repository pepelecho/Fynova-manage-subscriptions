package com.trama.fynova.core.designsystem.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Iconos de trazo (outline, 2 px, extremos redondeados) propios de Fynova.
 * Se tiñen con el color del `Icon`; así no dependemos de material-icons-extended.
 * Primera versión geométrica: se pulirán junto al diseño final.
 */
object FynovaIcons {
    private fun icon(name: String, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcToRelative(r, r, 0f, true, true, 2 * r, 0f)
        arcToRelative(r, r, 0f, true, true, -2 * r, 0f)
        close()
    }

    val Layers = icon("Layers") {
        moveTo(12f, 3f); lineTo(3f, 8f); lineTo(12f, 13f); lineTo(21f, 8f); close()
        moveTo(3f, 12f); lineTo(12f, 17f); lineTo(21f, 12f)
        moveTo(3f, 16f); lineTo(12f, 21f); lineTo(21f, 16f)
    }

    val Home = icon("Home") {
        moveTo(3f, 11f); lineTo(12f, 3f); lineTo(21f, 11f)
        moveTo(5f, 9.5f); verticalLineTo(20f); horizontalLineTo(19f); verticalLineTo(9.5f)
        moveTo(10f, 20f); verticalLineTo(14f); horizontalLineTo(14f); verticalLineTo(20f)
    }

    val Add = icon("Add") {
        moveTo(12f, 5f); verticalLineTo(19f)
        moveTo(5f, 12f); horizontalLineTo(19f)
    }

    val Minus = icon("Minus") {
        moveTo(5f, 12f); horizontalLineTo(19f)
    }

    val Copy = icon("Copy") {
        moveTo(9f, 9f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(9f); close()
        moveTo(5f, 15f); horizontalLineTo(4f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(5f)
    }

    val Calendar = icon("Calendar") {
        moveTo(5f, 6f); horizontalLineTo(19f); verticalLineTo(20f); horizontalLineTo(5f); close()
        moveTo(5f, 10f); horizontalLineTo(19f)
        moveTo(9f, 3f); verticalLineTo(7f)
        moveTo(15f, 3f); verticalLineTo(7f)
    }

    val Settings = icon("Settings") {
        circle(12f, 12f, 3f)
        // Engranaje de 8 dientes: cada diente es un trapecio entre radio 7 y radio 9,5.
        var first = true
        for (k in 0 until 8) {
            val c = k * 45.0
            for ((r, off) in listOf(7f to -14.0, 9.5f to -9.0, 9.5f to 9.0, 7f to 14.0)) {
                val a = Math.toRadians(c + off)
                val x = 12f + r * cos(a).toFloat()
                val y = 12f + r * sin(a).toFloat()
                if (first) { moveTo(x, y); first = false } else lineTo(x, y)
            }
        }
        close()
    }

    val Bell = icon("Bell") {
        moveTo(6f, 16f); verticalLineTo(11f)
        arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
        verticalLineTo(16f); lineTo(19.5f, 18f); horizontalLineTo(4.5f); close()
        moveTo(10f, 21f); horizontalLineTo(14f)
    }

    /** Campana rellena: recordatorios activados (la de trazo, `Bell`, es la de desactivados). */
    val BellFilled: ImageVector = ImageVector.Builder("BellFilled", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Black),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ) {
            moveTo(6f, 16f); verticalLineTo(11f)
            arcToRelative(6f, 6f, 0f, false, true, 12f, 0f)
            verticalLineTo(16f); lineTo(19.5f, 18f); horizontalLineTo(4.5f); close()
            moveTo(10f, 21f); horizontalLineTo(14f)
        }
    }.build()

    val Back = icon("Back") {
        moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
    }

    val Search = icon("Search") {
        circle(11f, 11f, 6f)
        moveTo(16f, 16f); lineTo(21f, 21f)
    }

    val Store = icon("Store") {
        moveTo(4f, 9f); lineTo(5.5f, 4f); horizontalLineTo(18.5f); lineTo(20f, 9f); close()
        moveTo(5f, 9f); verticalLineTo(20f); horizontalLineTo(19f); verticalLineTo(9f)
        moveTo(10f, 20f); verticalLineTo(14f); horizontalLineTo(14f); verticalLineTo(20f)
    }

    val Tag = icon("Tag") {
        moveTo(11f, 3f); horizontalLineTo(4f); verticalLineTo(10f); lineTo(14f, 20f); lineTo(21f, 13f); close()
        circle(8f, 7f, 1f)
    }

    val Repeat = icon("Repeat") {
        moveTo(4f, 12f); arcToRelative(8f, 8f, 0f, false, true, 14f, -5.3f)
        moveTo(18f, 3f); verticalLineTo(7f); horizontalLineTo(14f)
        moveTo(20f, 12f); arcToRelative(8f, 8f, 0f, false, true, -14f, 5.3f)
        moveTo(6f, 21f); verticalLineTo(17f); horizontalLineTo(10f)
    }

    val Card = icon("Card") {
        moveTo(3f, 6f); horizontalLineTo(21f); verticalLineTo(18f); horizontalLineTo(3f); close()
        moveTo(3f, 10f); horizontalLineTo(21f)
        moveTo(6f, 15f); horizontalLineTo(10f)
    }

    val Note = icon("Note") {
        moveTo(6f, 3f); horizontalLineTo(15f); lineTo(19f, 7f); verticalLineTo(21f); horizontalLineTo(6f); close()
        moveTo(9f, 12f); horizontalLineTo(16f)
        moveTo(9f, 16f); horizontalLineTo(14f)
    }

    val Palette = icon("Palette") {
        circle(12f, 12f, 9f)
        circle(8f, 11f, 1f)
        circle(11f, 7.5f, 1f)
        circle(15.5f, 8.5f, 1f)
        circle(16f, 13f, 1f)
    }

    val Moon = icon("Moon") {
        moveTo(21f, 12.8f)
        arcTo(9f, 9f, 0f, true, true, 11.2f, 3f)
        arcTo(7f, 7f, 0f, false, false, 21f, 12.8f)
        close()
    }

    val Drop = icon("Drop") {
        moveTo(12f, 3f)
        curveTo(12f, 3f, 5f, 10f, 5f, 15f)
        arcTo(7f, 7f, 0f, false, false, 19f, 15f)
        curveTo(19f, 10f, 12f, 3f, 12f, 3f)
        close()
    }

    val Coins = icon("Coins") {
        circle(9.5f, 9.5f, 5.5f)
        circle(14.5f, 14.5f, 5.5f)
    }

    val CloudUp = icon("CloudUp") {
        moveTo(7f, 18f); horizontalLineTo(17f)
        arcTo(4f, 4f, 0f, false, false, 17.5f, 10.1f)
        arcTo(6f, 6f, 0f, false, false, 6.2f, 9.6f)
        arcTo(4.2f, 4.2f, 0f, false, false, 7f, 18f)
        moveTo(12f, 16f); verticalLineTo(11f)
        moveTo(9.5f, 13.5f); lineTo(12f, 11f); lineTo(14.5f, 13.5f)
    }

    val Download = icon("Download") {
        moveTo(12f, 4f); verticalLineTo(15f)
        moveTo(7.5f, 11f); lineTo(12f, 15.5f); lineTo(16.5f, 11f)
        moveTo(5f, 20f); horizontalLineTo(19f)
    }

    val Info = icon("Info") {
        circle(12f, 12f, 9f)
        moveTo(12f, 11f); verticalLineTo(16f)
        moveTo(12f, 8f); horizontalLineTo(12.01f)
    }

    val Star = icon("Star") {
        for (k in 0 until 10) {
            val r = if (k % 2 == 0) 9.5f else 4.2f
            val a = Math.toRadians(-90.0 + k * 36.0)
            val x = 12f + r * cos(a).toFloat()
            val y = 12.5f + r * sin(a).toFloat()
            if (k == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    val Globe = icon("Globe") {
        circle(12f, 12f, 9f)
        moveTo(3f, 12f); horizontalLineTo(21f)
        moveTo(12f, 3f); curveTo(8f, 7f, 8f, 17f, 12f, 21f)
        moveTo(12f, 3f); curveTo(16f, 7f, 16f, 17f, 12f, 21f)
    }

    /** Escudo con marca de verificación: política de privacidad. */
    val Shield = icon("Shield") {
        moveTo(12f, 3f); lineTo(20f, 6f); verticalLineTo(12f)
        curveTo(20f, 16.5f, 16.5f, 20f, 12f, 21.5f)
        curveTo(7.5f, 20f, 4f, 16.5f, 4f, 12f)
        verticalLineTo(6f); close()
        moveTo(8.5f, 12f); lineTo(11f, 14.5f); lineTo(15.5f, 9.5f)
    }

    /** Documento con esquina doblada y líneas: términos y condiciones. */
    val Document = icon("Document") {
        moveTo(6f, 3f); horizontalLineTo(14f); lineTo(19f, 8f); verticalLineTo(21f); horizontalLineTo(6f); close()
        moveTo(14f, 3f); verticalLineTo(8f); horizontalLineTo(19f)
        moveTo(9f, 13f); horizontalLineTo(16f)
        moveTo(9f, 17f); horizontalLineTo(16f)
    }

    /** Corchetes angulares: licencias de código abierto. */
    val Code = icon("Code") {
        moveTo(8f, 7f); lineTo(3f, 12f); lineTo(8f, 17f)
        moveTo(16f, 7f); lineTo(21f, 12f); lineTo(16f, 17f)
        moveTo(13.5f, 5f); lineTo(10.5f, 19f)
    }

    val Pause = icon("Pause") {
        circle(12f, 12f, 9f)
        moveTo(10f, 9f); verticalLineTo(15f)
        moveTo(14f, 9f); verticalLineTo(15f)
    }

    val History = icon("History") {
        circle(12f, 12f, 9f)
        moveTo(12f, 7f); verticalLineTo(12f); lineTo(15f, 14f)
    }

    val Edit = icon("Edit") {
        moveTo(4f, 20f); horizontalLineTo(8f); lineTo(19f, 9f); lineTo(15f, 5f); lineTo(4f, 16f); close()
        moveTo(13f, 7f); lineTo(17f, 11f)
    }

    val Trash = icon("Trash") {
        moveTo(4f, 7f); horizontalLineTo(20f)
        moveTo(9f, 7f); verticalLineTo(4f); horizontalLineTo(15f); verticalLineTo(7f)
        moveTo(6f, 7f); lineTo(7f, 20f); horizontalLineTo(17f); lineTo(18f, 7f)
        moveTo(10f, 11f); verticalLineTo(16f)
        moveTo(14f, 11f); verticalLineTo(16f)
    }

    val ChevronDown = icon("ChevronDown") {
        moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f)
    }

    val ChevronLeft = icon("ChevronLeft") {
        moveTo(15f, 6f); lineTo(9f, 12f); lineTo(15f, 18f)
    }

    val List = icon("List") {
        moveTo(9f, 6f); horizontalLineTo(20f)
        moveTo(9f, 12f); horizontalLineTo(20f)
        moveTo(9f, 18f); horizontalLineTo(20f)
        moveTo(4f, 6f); horizontalLineTo(4.5f)
        moveTo(4f, 12f); horizontalLineTo(4.5f)
        moveTo(4f, 18f); horizontalLineTo(4.5f)
    }

    val ChevronRight = icon("ChevronRight") {
        moveTo(9f, 6f); lineTo(15f, 12f); lineTo(9f, 18f)
    }

    val Check = icon("Check") {
        moveTo(5f, 12.5f); lineTo(10f, 17.5f); lineTo(19f, 7f)
    }

    val Grid = icon("Grid") {
        moveTo(4f, 4f); horizontalLineTo(10f); verticalLineTo(10f); horizontalLineTo(4f); close()
        moveTo(14f, 4f); horizontalLineTo(20f); verticalLineTo(10f); horizontalLineTo(14f); close()
        moveTo(4f, 14f); horizontalLineTo(10f); verticalLineTo(20f); horizontalLineTo(4f); close()
        moveTo(14f, 14f); horizontalLineTo(20f); verticalLineTo(20f); horizontalLineTo(14f); close()
    }

    val Tune = icon("Tune") {
        moveTo(4f, 7f); horizontalLineTo(20f)
        moveTo(4f, 12f); horizontalLineTo(20f)
        moveTo(4f, 17f); horizontalLineTo(20f)
        circle(9f, 7f, 1.6f)
        circle(15f, 12f, 1.6f)
        circle(8f, 17f, 1.6f)
    }
}
