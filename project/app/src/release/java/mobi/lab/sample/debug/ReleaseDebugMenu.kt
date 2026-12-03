package mobi.lab.sample.debug

import androidx.compose.runtime.Composable
import mobi.lab.sample.common.debug.DebugMenu
import mobi.lab.sample.common.debug.DebugMenuContext

class ReleaseDebugMenu : DebugMenu {
    override val isEnabled: Boolean = false

    @Composable
    override fun Content(context: DebugMenuContext, onDismiss: () -> Unit) {
        // No-op in release builds
    }
}
