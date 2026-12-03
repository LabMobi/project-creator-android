package mobi.lab.sample.common.ui

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import mobi.lab.components.compose.widget.button.LabButtonDefaults
import mobi.lab.components.compose.widget.button.LabIconButton
import mobi.lab.components.compose.widget.topappbar.LabTopAppBar
import mobi.lab.components.compose.widget.topappbar.LabTopAppBarDefaults
import mobi.lab.components.compose.widget.topappbar.NavConfig
import mobi.lab.sample.common.debug.DebugMenuContext
import mobi.lab.sample.common.debug.LocalDebugMenu

/**
 * Application wrapper around [LabTopAppBar] that optionally enables a long-click on the toolbar
 * title to open the build-variant [LocalDebugMenu] overlay on top of the active screen.
 *
 * In release builds (or when [debugContext] is `null`), this delegates directly to [LabTopAppBar]
 * without attaching click/long-click modifiers or allocating debug overlay state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopAppBar(
    title: String?,
    modifier: Modifier = Modifier,
    navConfig: NavConfig? = null,
    titleStyle: TextStyle = LabTopAppBarDefaults.topAppBarTitleStyle,
    colors: TopAppBarColors = LabTopAppBarDefaults.topAppBarColors(),
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = LabTopAppBarDefaults.topAppBarExpandedHeight,
    windowInsets: WindowInsets = LabTopAppBarDefaults.topAppBarWindowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    debugContext: (() -> DebugMenuContext)? = null,
) {
    val debugMenu = LocalDebugMenu.current
    if (!debugMenu.isEnabled || debugContext == null || title == null) {
        LabTopAppBar(
            title = title,
            modifier = modifier,
            navConfig = navConfig,
            titleStyle = titleStyle,
            colors = colors,
            actions = actions,
            expandedHeight = expandedHeight,
            windowInsets = windowInsets,
            scrollBehavior = scrollBehavior,
        )
        return
    }

    var showDebugMenu by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    if (showDebugMenu) {
        debugMenu.Content(
            context = debugContext(),
            onDismiss = { showDebugMenu = false },
        )
    }

    LabTopAppBar(
        title = {
            Text(
                text = title,
                color = colors.titleContentColor,
                style = titleStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDebugMenu = true
                    },
                ),
            )
        },
        modifier = modifier,
        navigationIcon = {
            if (navConfig != null) {
                LabIconButton(
                    icon = navConfig.icon,
                    contentDescription = navConfig.contentDescription,
                    onClick = navConfig.onClick,
                    colors = LabButtonDefaults.iconButtonColors().copy(
                        containerColor = colors.containerColor,
                        contentColor = colors.navigationIconContentColor,
                    ),
                )
            }
        },
        actions = actions,
        expandedHeight = expandedHeight,
        windowInsets = windowInsets,
        colors = colors,
        scrollBehavior = scrollBehavior,
    )
}
