package com.example.ben.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ben.theme.ThemeColors
import com.example.ben.ui.theme.BenMotion

private val CircleSize = 56.dp
private val RingWidth = 3.dp
private val RingGap = 3.dp

/** The circle plus its ring space: 56 + 2 × (3 gap + 3 ring) = 68dp. */
private val CellSize = CircleSize + (RingGap + RingWidth) * 2

/**
 * One theme in the grid (spec_custom §10.2): the 3-part disc, its name underneath, a ring in
 * the theme's highlight when selected, and a little press squeeze.
 */
@Composable
fun ThemeCircleCell(
    name: String,
    colors: ThemeColors,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = BenMotion.arc(),
        label = "circlePress",
    )
    Column(
        modifier = modifier
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(CellSize)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
            contentAlignment = Alignment.Center,
        ) {
            SelectedRing(selected)
            ThemeCircle(colors = colors, outline = MaterialTheme.colorScheme.outlineVariant)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            // The circle's own label already says the name; don't read it twice.
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp).clearAndSetSemantics {},
        )
    }
}

/** The selection ring: springs in (0.85 → 1, slight bounce), gone at once when unselected. */
@Composable
private fun SelectedRing(selected: Boolean) {
    if (!selected) return
    val scale = remember { Animatable(0.85f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, BenMotion.spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
    }
    val ring = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(CellSize).graphicsLayer { scaleX = scale.value; scaleY = scale.value }) {
        val w = RingWidth.toPx()
        drawCircle(ring, radius = size.minDimension / 2f - w / 2f, style = Stroke(width = w))
    }
}

/**
 * The disc: left half = Primary (background), top-right quarter = Secondary (surface),
 * bottom-right quarter = Accent (highlight), with a thin outline so it never disappears into the
 * screen. Colours crossfade when the mode flips.
 */
@Composable
fun ThemeCircle(colors: ThemeColors, outline: Color, modifier: Modifier = Modifier, size: Dp = CircleSize) {
    val background by animateColorAsState(colors.background, BenMotion.tween(300), label = "circleBg")
    val surface by animateColorAsState(colors.surface, BenMotion.tween(300), label = "circleSurface")
    val highlight by animateColorAsState(colors.highlight, BenMotion.tween(300), label = "circleHighlight")
    Canvas(modifier.size(size)) {
        val d = this.size.minDimension
        val box = Size(d, d)
        // Compose angles: 0° = 3 o'clock, positive = clockwise.
        drawArc(background, startAngle = 90f, sweepAngle = 180f, useCenter = true, size = box)
        drawArc(surface, startAngle = 270f, sweepAngle = 90f, useCenter = true, size = box)
        drawArc(highlight, startAngle = 0f, sweepAngle = 90f, useCenter = true, size = box)
        drawCircle(outline, radius = d / 2f, style = Stroke(width = 1.dp.toPx()))
    }
}
