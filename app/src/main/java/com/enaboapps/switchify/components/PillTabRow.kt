package com.enaboapps.switchify.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

data class PillTab(
    val label: String,
    val icon: ImageVector? = null
)

private val TrackHeight = 48.dp
private val TrackShape = RoundedCornerShape(14.dp)
private val IndicatorPadding = 4.dp
private val IndicatorShape = RoundedCornerShape(10.dp)
private val TabIconSize = 20.dp
private val TabIconSpacing = 6.dp

/**
 * Sliding tab switcher shared across the app. A high-contrast onSurface indicator
 * glides between equal-width tabs on a borderless surfaceContainerHigh track,
 * matching the PC control surface switcher.
 */
@Composable
fun PillTabRow(
    tabs: List<PillTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    wrapTabsOnOverflow: Boolean = false
) {
    if (tabs.isEmpty()) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = TrackShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val labelStyle = MaterialTheme.typography.labelLarge
            val trackHeight = if (wrapTabsOnOverflow) with(LocalDensity.current) {
                val textMeasurer = rememberTextMeasurer()
                val labelSizes = tabs.map { tab ->
                    textMeasurer.measure(tab.label, style = labelStyle, softWrap = false).size
                }
                val inset = 2 * IndicatorPadding.roundToPx()
                val widestTab = tabs.indices.maxOf { index ->
                    val iconWidth = if (tabs[index].icon == null) 0 else
                        TabIconSize.roundToPx() + TabIconSpacing.roundToPx()
                    labelSizes[index].width + inset + iconWidth
                }
                val availableWidth = maxWidth.roundToPx()
                if (widestTab > availableWidth / tabs.size) {
                    val columns = if (widestTab <= availableWidth / 2) 2 else 1
                    val stackedTabWidth = maxWidth / columns
                    Column(Modifier.selectableGroup()) {
                        tabs.indices.chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth()) {
                                row.forEach { index ->
                                    PillTabItem(
                                        tab = tabs[index],
                                        selected = index == selectedIndex,
                                        enabled = enabled,
                                        onClick = { onTabSelected(index) },
                                        modifier = Modifier
                                            .width(stackedTabWidth)
                                            .heightIn(min = TrackHeight),
                                        stacked = true
                                    )
                                }
                            }
                        }
                    }
                    return@BoxWithConstraints
                }
                maxOf(TrackHeight, (labelSizes.maxOf { it.height } + inset).toDp())
            } else TrackHeight
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, tabs.lastIndex),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "pillTabIndicatorOffset"
            )

            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                    .width(tabWidth)
                    .height(trackHeight)
                    .padding(IndicatorPadding)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface,
                        shape = IndicatorShape
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .selectableGroup()
            ) {
                tabs.forEachIndexed { index, tab ->
                    PillTabItem(
                        tab = tab,
                        selected = index == selectedIndex,
                        enabled = enabled,
                        onClick = { onTabSelected(index) },
                        modifier = Modifier
                            .width(tabWidth)
                            .fillMaxHeight(),
                        stacked = false
                    )
                }
            }
        }
    }
}

@Composable
private fun PillTabItem(
    tab: PillTab,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
    stacked: Boolean
) {
    val colors = MaterialTheme.colorScheme
    val contentColor = when {
        !enabled -> colors.onSurfaceVariant
        selected -> colors.surface
        else -> colors.onSurface
    }
    Row(
        modifier = modifier
            .selectable(selected = selected, enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(IndicatorPadding)
            .clip(IndicatorShape)
            .background(if (stacked && selected) colors.onSurface else Color.Transparent)
            .semantics { contentDescription = tab.label },
        horizontalArrangement = Arrangement.spacedBy(TabIconSpacing, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tab.icon?.let { icon ->
            Icon(icon, contentDescription = null, modifier = Modifier.size(TabIconSize), tint = contentColor)
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelLarge,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = if (stacked) Int.MAX_VALUE else 1,
            overflow = if (stacked) TextOverflow.Clip else TextOverflow.Ellipsis
        )
    }
}

/**
 * Fade-through transition for switching tab content, matching the PC control
 * surface transitions.
 */
@Composable
fun <T> AnimatedTabContent(
    targetState: T,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = targetState,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        initialOffsetY = { it / 24 }
                    )) togetherWith
                fadeOut(spring(stiffness = Spring.StiffnessMedium))
        },
        label = "tabContent"
    ) { state ->
        content(state)
    }
}
