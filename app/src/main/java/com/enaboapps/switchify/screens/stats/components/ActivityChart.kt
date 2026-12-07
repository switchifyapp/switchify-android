package com.enaboapps.switchify.screens.stats.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.enaboapps.switchify.components.Panel
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.stats.models.ActivitySummary
import com.enaboapps.switchify.service.stats.models.DailyActivity
import com.enaboapps.switchify.service.stats.models.summarize
import com.enaboapps.switchify.utils.StatsFormatter
import kotlin.math.max

/**
 * Simple bar chart for displaying daily activity.
 */
@Composable
fun ActivityChart(
    data: List<DailyActivity>,
    title: String,
    modifier: Modifier = Modifier
) {
    Panel(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val summary = data.summarize()
            if (summary == null) {
                Text(
                    text = stringResource(R.string.stats_no_data_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                val chartDescription = activityChartDescription(summary)
                SimpleBarChart(
                    data = data,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(top = 16.dp)
                        .semantics { contentDescription = chartDescription }
                )
            }
        }
    }
}

@Composable
private fun activityChartDescription(summary: ActivitySummary): String =
    pluralStringResource(
        R.plurals.stats_activity_chart_description,
        summary.dayCount,
        summary.dayCount,
        StatsFormatter.formatNumber(summary.totalActions),
        summary.busiestDay.date,
        StatsFormatter.formatNumber(summary.busiestDay.totalActions)
    )

@Composable
private fun SimpleBarChart(
    data: List<DailyActivity>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        if (data.isEmpty()) return@Canvas

        val maxValue = max(
            data.maxOfOrNull { it.totalActions } ?: 1,
            1
        ).toFloat()

        val barWidth = size.width / (data.size * 2)
        val spacing = barWidth / 2

        data.forEachIndexed { index, activity ->
            val barHeight = (activity.totalActions / maxValue) * size.height

            val x = index * (barWidth * 2) + spacing
            val y = size.height - barHeight

            drawRect(
                color = primaryColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight)
            )
        }
    }
}
