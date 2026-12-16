package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

/**
 * Lightweight, ABI-stable multi-line wrapping flow layout built directly on Compose's core
 * [Layout] primitive. Replaces experimental `FlowRow` to avoid Compose foundation compile/runtime
 * signature mismatches across 1.7.x / 1.9.x artifacts.
 */
@Composable
fun WrapChipFlow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 8.dp,
    verticalSpacing: Dp = 8.dp,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val hSpacePx = horizontalSpacing.roundToPx()
        val vSpacePx = verticalSpacing.roundToPx()
        val maxRowWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
        val childConstraints = constraints.copy(minWidth = 0, minHeight = 0)

        data class FlowLine(
            val items: MutableList<Placeable> = mutableListOf(),
            var width: Int = 0,
            var height: Int = 0
        )

        val lines = mutableListOf<FlowLine>()
        var currentLine = FlowLine()

        measurables.forEach { measurable ->
            val placeable = measurable.measure(childConstraints)
            val candidateWidth = if (currentLine.items.isEmpty()) {
                placeable.width
            } else {
                currentLine.width + hSpacePx + placeable.width
            }
            if (currentLine.items.isNotEmpty() && candidateWidth > maxRowWidth) {
                lines.add(currentLine)
                currentLine = FlowLine()
            }
            if (currentLine.items.isNotEmpty()) {
                currentLine.width += hSpacePx
            }
            currentLine.items.add(placeable)
            currentLine.width += placeable.width
            currentLine.height = max(currentLine.height, placeable.height)
        }
        if (currentLine.items.isNotEmpty()) {
            lines.add(currentLine)
        }

        val maxContentWidth = lines.maxOfOrNull { it.width } ?: 0
        val totalContentHeight = if (lines.isEmpty()) {
            0
        } else {
            lines.sumOf { it.height } + vSpacePx * (lines.size - 1)
        }

        val layoutWidth = if (constraints.hasBoundedWidth) {
            max(constraints.minWidth, maxContentWidth).coerceAtMost(constraints.maxWidth)
        } else {
            max(constraints.minWidth, maxContentWidth)
        }
        val layoutHeight = totalContentHeight.coerceIn(
            constraints.minHeight,
            if (constraints.hasBoundedHeight) constraints.maxHeight else Int.MAX_VALUE
        )

        layout(layoutWidth, layoutHeight) {
            var y = 0
            lines.forEach { line ->
                var x = horizontalAlignment.align(
                    size = line.width,
                    space = layoutWidth,
                    layoutDirection = layoutDirection
                )
                line.items.forEach { placeable ->
                    val yOffset = y + (line.height - placeable.height) / 2
                    placeable.placeRelative(x = x, y = yOffset)
                    x += placeable.width + hSpacePx
                }
                y += line.height + vSpacePx
            }
        }
    }
}
