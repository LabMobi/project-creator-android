package mobi.lab.sample.debug

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import mobi.lab.sample.common.debug.DebugMenu
import mobi.lab.sample.common.debug.DebugMenuContext
import mobi.lab.sample.common.platform.LogoutMonitor
import mobi.lab.scrolls.LogViewBuilder

class DevDebugMenu : DebugMenu {
    override val isEnabled: Boolean = true

    @Composable
    override fun Content(context: DebugMenuContext, onDismiss: () -> Unit) {
        val androidContext = LocalContext.current
        DebugMenuSheet(
            debugContext = context,
            onDismiss = onDismiss,
            onScrollsClicked = {
                onDismiss()
                LogViewBuilder()
                    .defaultLogs()
                    .launchActivity(androidContext)
            },
            onCrashClicked = { error("Test crash triggered from DebugMenuSheet") },
            onLogoutClicked = {
                onDismiss()
                LogoutMonitor.logout()
            },
        )
    }
}
