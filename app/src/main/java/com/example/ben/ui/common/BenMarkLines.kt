package com.example.ben.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp

/**
 * Ben's mark (the owner's `Icons=)/Ben.svg`: a "b" with an "e" inside, drawn as lines), fitted
 * and centred in the space it's given. [brush] colours the lines (spread over the mark from its
 * top-left to its bottom-right corner); [strokeWidth] stays the same whatever the size.
 * The launcher icon (res/drawable/ic_launcher_foreground.xml) holds the same path.
 */
@Composable
fun BenMarkLines(brush: Brush, strokeWidth: Dp, modifier: Modifier = Modifier) {
    val path = remember { PathParser().parsePathString(BenMarkArt.PATH).toPath() }
    Canvas(modifier) {
        val fit = minOf(size.width / BenMarkArt.WIDTH, size.height / BenMarkArt.HEIGHT)
        val left = (size.width - BenMarkArt.WIDTH * fit) / 2f
        val top = (size.height - BenMarkArt.HEIGHT * fit) / 2f
        translate(left, top) {
            scale(fit, pivot = Offset.Zero) {
                drawPath(
                    path = path,
                    brush = brush,
                    style = Stroke(
                        width = strokeWidth.toPx() / fit,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

/** The mark's art, in the SVG's own units (its viewBox is 1079 x 1347, lines included). */
object BenMarkArt {
    const val WIDTH = 1079f
    const val HEIGHT = 1347f

    /** A brush running from the mark's top-left corner to its bottom-right one. */
    fun diagonal(from: Color, to: Color): Brush =
        Brush.linearGradient(listOf(from, to), start = Offset.Zero, end = Offset(WIDTH, HEIGHT))

    const val PATH =
        "M271.351 291.963V24H24V291.963M271.351 291.963V367.122M271.351 291.963H24M271.351 367.122" +
            "C349.448 319.444 441.197 291.963 539.314 291.963C823.723 291.963 1054.63 522.867 1054.63 807.277" +
            "C1054.63 993.569 955.559 1156.91 807.277 1247.43M271.351 367.122V807.277M807.277 1247.43" +
            "C729.18 1295.11 637.431 1322.59 539.314 1322.59C441.197 1322.59 349.448 1295.11 271.351 1247.43" +
            "M807.277 1247.43V807.277M271.351 1247.43V1322.59H24V291.963M271.351 1247.43V807.277M807.277 807.277" +
            "C807.277 758.484 794.207 712.719 771.381 673.295C725.021 593.226 638.414 539.314 539.314 539.314" +
            "C440.214 539.314 353.607 593.226 307.247 673.295C284.421 712.719 271.351 758.484 271.351 807.277" +
            "M807.277 807.277C807.277 847.786 798.269 886.208 782.148 920.646C739.414 1011.94 646.698 1075.24 539.314 1075.24" +
            "C431.93 1075.24 339.214 1011.94 296.48 920.646C280.359 886.208 271.351 847.786 271.351 807.277" +
            "M307.247 673.295H771.381M782.148 920.646H296.48"
}
