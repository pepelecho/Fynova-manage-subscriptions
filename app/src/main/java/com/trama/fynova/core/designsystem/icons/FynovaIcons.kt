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

    val Back = icon("Back") {
        moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f)
    }

    val Search = icon("Search") {
        circle(11f, 11f, 6f)
        moveTo(16f, 16f); lineTo(21f, 21f)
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
