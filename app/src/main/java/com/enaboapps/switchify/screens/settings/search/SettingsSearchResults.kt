package com.enaboapps.switchify.screens.settings.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.enaboapps.switchify.R
import com.enaboapps.switchify.components.Panel
import com.enaboapps.switchify.theme.Dimens

@Composable
fun SettingsSearchResults(
    query: String,
    onOpen: (SettingsSearchEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val resources = LocalResources.current
    val items = remember(resources) {
        GeneratedSettingsSearchIndex.entries.map { entry ->
            SettingsSearchItem(
                entry = entry,
                title = resources.getString(entry.titleResId),
                summary = entry.summaryResId?.let(resources::getString),
                explanation = entry.explanationResId?.let(resources::getString),
                path = listOfNotNull(entry.screenTitleResId, entry.sectionTitleResId).map(resources::getString)
            )
        }
    }
    val results = remember(query) { SettingsSearchRanker.rank(query, items) }

    when {
        query.isBlank() -> SearchMessage(stringResource(R.string.settings_search_hint), modifier)
        results.isEmpty() -> SearchMessage(stringResource(R.string.settings_search_no_results, query.trim()), modifier)
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Dimens.spaceM, vertical = Dimens.spaceS),
            verticalArrangement = Arrangement.spacedBy(Dimens.spaceXs)
        ) {
            items(results, key = { "${it.entry.route}/${it.entry.tab}/${it.entry.titleResId}" }) { item ->
                SearchResultRow(item) { onOpen(item.entry) }
            }
        }
    }
}

@Composable
private fun SearchMessage(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = Dimens.spaceL, vertical = Dimens.spaceM)
    )
}

@Composable
private fun SearchResultRow(item: SettingsSearchItem, onClick: () -> Unit) {
    Panel(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, onClick = onClick) {
        Column(modifier = Modifier.padding(Dimens.spaceM)) {
            Text(text = item.title, style = MaterialTheme.typography.titleMedium)
            if (!item.summary.isNullOrBlank()) {
                Text(
                    text = item.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.path.isNotEmpty()) {
                Text(
                    text = item.path.joinToString(" › "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = Dimens.spaceXs)
                )
            }
        }
    }
}
