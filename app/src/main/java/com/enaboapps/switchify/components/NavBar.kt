package com.enaboapps.switchify.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.enaboapps.switchify.theme.Dimens

data class NavBarAction(
    val textResId: Int? = null,
    val icon: ImageVector? = null,
    val contentDescription: String? = null,
    val onClick: () -> Unit
)

@Composable
fun NavBar(
    title: String,
    titleContent: (@Composable () -> Unit)? = null,
    navController: NavController? = null,
    actions: List<NavBarAction> = emptyList(),
    trailingContent: @Composable RowScope.() -> Unit = {},
    showBackButton: Boolean? = null,
    onBackPressed: (() -> Unit)? = null
) {
    val canGoBack = showBackButton ?: (navController?.previousBackStackEntry != null)
    val scheme = MaterialTheme.colorScheme
    val showLargeTitle = showBackButton == null && !canGoBack && titleContent == null

    Surface(color = scheme.background, contentColor = scheme.onBackground) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                .heightIn(min = 56.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canGoBack) {
                IconButton(
                    onClick = { onBackPressed?.invoke() ?: navController?.popBackStack() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(scheme.surfaceContainerHigh, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = scheme.onBackground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (canGoBack) Dimens.spaceXs else Dimens.spaceS),
                contentAlignment = Alignment.CenterStart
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
    }
}
