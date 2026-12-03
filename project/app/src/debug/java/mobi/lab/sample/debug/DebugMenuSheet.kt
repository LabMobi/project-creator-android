package mobi.lab.sample.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mobi.lab.components.compose.theme.LabTheme
import mobi.lab.components.compose.widget.button.LabButton
import mobi.lab.components.compose.widget.button.LabOutlinedButton
import mobi.lab.sample.BuildConfig
import mobi.lab.sample.R
import mobi.lab.sample.common.debug.DebugAction
import mobi.lab.sample.common.debug.DebugMenuContext
import mobi.lab.sample.common.ui.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugMenuSheet(
    debugContext: DebugMenuContext,
    onDismiss: () -> Unit,
    onScrollsClicked: () -> Unit,
    onCrashClicked: () -> Unit,
    onLogoutClicked: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LabTheme.colors.surface,
        contentColor = LabTheme.colors.onSurface,
    ) {
        DebugMenuSheetContent(
            debugContext = debugContext,
            versionInfo = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
            buildType = BuildConfig.BUILD_TYPE,
            onActionClicked = { action ->
                onDismiss()
                action.onClick()
            },
            onScrollsClicked = onScrollsClicked,
            onCrashClicked = onCrashClicked,
            onLogoutClicked = onLogoutClicked,
        )
    }
}

@Composable
private fun DebugMenuSheetContent(
    debugContext: DebugMenuContext,
    versionInfo: String,
    buildType: String,
    onActionClicked: (DebugAction) -> Unit,
    onScrollsClicked: () -> Unit,
    onCrashClicked: () -> Unit,
    onLogoutClicked: () -> Unit,
) {
    val infoItems = buildList {
        add(stringResource(R.string.text_debug_info_screen) to debugContext.screenName)
        add(stringResource(R.string.text_debug_info_version) to versionInfo)
        add(stringResource(R.string.text_debug_info_build_type) to buildType)
        addAll(debugContext.info)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.title_debug),
            style = LabTheme.typography.titleLarge,
            color = LabTheme.colors.onSurface,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.text_debug_menu_description),
            style = LabTheme.typography.bodyMedium,
            color = LabTheme.colors.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(16.dp))

        DebugInfoSection(infoItems = infoItems)

        if (debugContext.actions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.text_debug_section_screen_actions),
                style = LabTheme.typography.labelLarge,
                color = LabTheme.colors.primary,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                debugContext.actions.forEach { action ->
                    LabOutlinedButton(
                        onClick = { onActionClicked(action) },
                        text = action.label,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.text_debug_section_actions),
            style = LabTheme.typography.labelLarge,
            color = LabTheme.colors.primary,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LabButton(
                onClick = onScrollsClicked,
                text = stringResource(R.string.button_view_logs),
                modifier = Modifier.fillMaxWidth(),
            )

            if (debugContext.isAuthenticated) {
                LabOutlinedButton(
                    onClick = onLogoutClicked,
                    text = stringResource(R.string.button_invalidate),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            LabOutlinedButton(
                onClick = onCrashClicked,
                text = stringResource(R.string.button_crash),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun DebugInfoSection(infoItems: List<Pair<String, String>>) {
    Text(
        text = stringResource(R.string.text_debug_section_info),
        style = LabTheme.typography.labelLarge,
        color = LabTheme.colors.primary,
    )

    Spacer(modifier = Modifier.height(8.dp))

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = LabTheme.colors.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            infoItems.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = LabTheme.colors.outlineVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = label,
                        style = LabTheme.typography.bodyMedium,
                        color = LabTheme.colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = value,
                        style = LabTheme.typography.bodyMedium,
                        color = LabTheme.colors.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Preview(name = "Light", showBackground = true)
@Composable
private fun PreviewDebugMenuSheetLight() {
    AppTheme(isDark = false) {
        Surface(color = LabTheme.colors.surface) {
            DebugMenuSheetContent(
                debugContext = DebugMenuContext(
                    screenName = "MainScreen",
                    isAuthenticated = true,
                    info = listOf("Logout dialog" to "false"),
                    actions = listOf(DebugAction(label = "Sample screen action", onClick = {})),
                ),
                versionInfo = "0.0.1 (1)",
                buildType = "debug",
                onActionClicked = {},
                onScrollsClicked = {},
                onCrashClicked = {},
                onLogoutClicked = {},
            )
        }
    }
}

@Preview(name = "Dark", showBackground = true)
@Composable
private fun PreviewDebugMenuSheetDark() {
    AppTheme(isDark = true) {
        Surface(color = LabTheme.colors.surface) {
            DebugMenuSheetContent(
                debugContext = DebugMenuContext(
                    screenName = "LoginScreen",
                    isAuthenticated = false,
                    info = listOf("State" to "Default"),
                ),
                versionInfo = "0.0.1 (1)",
                buildType = "debug",
                onActionClicked = {},
                onScrollsClicked = {},
                onCrashClicked = {},
                onLogoutClicked = {},
            )
        }
    }
}
