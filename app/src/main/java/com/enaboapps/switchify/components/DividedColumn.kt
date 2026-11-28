package com.enaboapps.switchify.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private class DividerOffsets {
    var values: IntArray = IntArray(0)
}

private val DividerThickness = 1.dp
private val DividerInset = 16.dp
private val MinRowHeight = 24.dp

@Composable
fun DividedColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    val offsets = remember { DividerOffsets() }

    Layout(
        content = content,
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val thickness = DividerThickness.toPx()
                val inset = DividerInset.toPx()
                val startX = if (layoutDirection == LayoutDirection.Ltr) inset else 0f
                val endX = if (layoutDirection == LayoutDirection.Ltr) size.width else size.width - inset
                offsets.values.forEach { y ->
                    val lineY = y + thickness / 2f
                    drawLine(
                        color = dividerColor,
                        start = Offset(startX, lineY),
                        end = Offset(endX, lineY),
                        strokeWidth = thickness
                    )
                }
            }
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints.copy(minHeight = 0)) }
        val width = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            placeables.maxOfOrNull { it.width } ?: 0
        }
        val height = placeables.sumOf { it.height }.coerceAtLeast(constraints.minHeight)
        val minRowHeight = MinRowHeight.roundToPx()
        val boundaries = mutableListOf<Int>()
        var y = 0
        var seenRow = false
        placeables.forEach { placeable ->
            if (placeable.height >= minRowHeight) {
                if (seenRow) boundaries.add(y)
                seenRow = true
            }
            y += placeable.height
        }
        offsets.values = boundaries.toIntArray()
        layout(width, height) {
            var top = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(0, top)
                top += placeable.height
            }
        }
    }
}
