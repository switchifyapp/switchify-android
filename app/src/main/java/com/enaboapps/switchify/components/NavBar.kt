package com.enaboapps.switchify.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.enaboapps.switchify.R
import com.enaboapps.switchify.theme.Dimens

data class NavBarAction(
    val textResId: Int? = null,
    val icon: ImageVector? = null,
    val contentDescription: String? = null,
    val onClick: () -> Unit
)

data class NavBarSearch(
    val query: String,
    val onQueryChange: (String) -> Unit,
    val expanded: Boolean,
    val onExpandedChange: (Boolean) -> Unit,
    val label: String,
    val closeLabel: String
)

private const val SEARCH_ANIMATION_MS = 260

@Composable
fun NavBar(
    title: String,
    titleContent: (@Composable () -> Unit)? = null,
    navController: NavController? = null,
    actions: List<NavBarAction> = emptyList(),
    trailingContent: @Composable RowScope.() -> Unit = {},
    showBackButton: Boolean? = null,
    onBackPressed: (() -> Unit)? = null,
    search: NavBarSearch? = null
) {
    val canGoBack = showBackButton ?: (navController?.previousBackStackEntry != null)
    val scheme = MaterialTheme.colorScheme
    val showLargeTitle = showBackButton == null && !canGoBack && titleContent == null
    val searchExpanded = search?.expanded == true
    val keyboard = LocalSoftwareKeyboardController.current
    val closeSearch = {
        keyboard?.hide()
        search?.onQueryChange("")
        search?.onExpandedChange(false)
    }

    BackHandler(enabled = searchExpanded) { closeSearch() }

    Surface(color = scheme.background, contentColor = scheme.onBackground) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedVisibility(
                visible = canGoBack && !searchExpanded,
                enter = fadeIn(tween(SEARCH_ANIMATION_MS)) +
                    expandHorizontally(tween(SEARCH_ANIMATION_MS), expandFrom = Alignment.Start),
                exit = fadeOut(tween(SEARCH_ANIMATION_MS)) +
                    shrinkHorizontally(tween(SEARCH_ANIMATION_MS), shrinkTowards = Alignment.Start)
            ) {
                IconButton(
                    onClick = { onBackPressed?.invoke() ?: navController?.popBackStack() },
                    modifier = Modifier
                        .padding(end = Dimens.spaceXs)
                        .size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(scheme.surfaceContainerHigh, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.system_back),
                            tint = scheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (canGoBack && !searchExpanded) 0.dp else Dimens.spaceS),
                contentAlignment = Alignment.CenterStart
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !searchExpanded,
                    enter = fadeIn(tween(SEARCH_ANIMATION_MS)),
                    exit = fadeOut(tween(SEARCH_ANIMATION_MS / 2))
                ) {
                    titleContent?.invoke() ?: Text(
                        text = title,
                        style = if (showLargeTitle) {
                            MaterialTheme.typography.headlineMedium
                        } else {
                            MaterialTheme.typography.titleLarge
                        },
                        color = scheme.onBackground,
                        maxLines = if (showLargeTitle) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .padding(vertical = if (showLargeTitle) Dimens.spaceXs else 0.dp)
                            .semantics { heading() }
                    )
                }
                if (search != null) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = searchExpanded,
                        modifier = Modifier.align(Alignment.CenterEnd),
                        enter = fadeIn(tween(SEARCH_ANIMATION_MS)) +
                            expandHorizontally(tween(SEARCH_ANIMATION_MS), expandFrom = Alignment.End),
                        exit = fadeOut(tween(SEARCH_ANIMATION_MS)) +
                            shrinkHorizontally(tween(SEARCH_ANIMATION_MS), shrinkTowards = Alignment.End)
                    ) {
                        NavBarSearchField(search)
                    }
                }
            }

            if (!searchExpanded) {
                actions.forEach { action ->
                    if (action.icon != null) {
                        IconButton(onClick = action.onClick) {
                            Icon(
                                imageVector = action.icon,
                                contentDescription = action.contentDescription,
                                tint = scheme.onBackground
                            )
                        }
                    } else if (action.textResId != null) {
                        TextButton(
                            onClick = action.onClick,
                            colors = ButtonDefaults.textButtonColors(contentColor = scheme.onBackground)
                        ) {
                            Text(stringResource(action.textResId))
                        }
                    }
                }
                trailingContent()
            }

            if (search != null) {
                IconButton(
                    onClick = { if (searchExpanded) closeSearch() else search.onExpandedChange(true) },
                    modifier = Modifier.size(48.dp)
                ) {
                    AnimatedContent(
                        targetState = searchExpanded,
                        transitionSpec = {
                            (fadeIn(tween(SEARCH_ANIMATION_MS)) + scaleIn(tween(SEARCH_ANIMATION_MS), initialScale = 0.6f))
                                .togetherWith(fadeOut(tween(SEARCH_ANIMATION_MS / 2)) + scaleOut(tween(SEARCH_ANIMATION_MS / 2), targetScale = 0.6f))
                        },
                        label = "navBarSearchIcon"
                    ) { expanded ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(scheme.surfaceContainerHigh, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (expanded) search.closeLabel else search.label,
                                tint = scheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavBarSearchField(search: NavBarSearch) {
    val scheme = MaterialTheme.colorScheme
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    BasicTextField(
        value = search.query,
        onValueChange = search.onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = Dimens.spaceXs)
            .focusRequester(focusRequester)
            .semantics { contentDescription = search.label },
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .background(scheme.surface, RoundedCornerShape(12.dp))
                    .padding(horizontal = Dimens.spaceS),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = Dimens.spaceXs)
                        .size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (search.query.isEmpty()) {
                        Text(
                            text = search.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clearAndSetSemantics {}
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}
