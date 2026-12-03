package mobi.lab.sample.common.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * A context-specific debug action supplied by the active screen.
 */
data class DebugAction(val label: String, val onClick: () -> Unit)

/**
 * Debug metadata and optional context-specific actions for the active screen.
 */
data class DebugMenuContext(
    val screenName: String,
    val isAuthenticated: Boolean = true,
    val info: List<Pair<String, String>> = emptyList(),
    val actions: List<DebugAction> = emptyList(),
)

/**
 * Displays a build-variant-specific debug overlay on top of the active screen without navigating.
 *
 * Implemented in `src/debug` to present a debug bottom sheet and as a no-op in `src/release`
 * so release builds do not pull in debug UI or logging tools.
 */
interface DebugMenu {
    val isEnabled: Boolean

    @Composable
    fun Content(context: DebugMenuContext, onDismiss: () -> Unit)
}

private object NoOpDebugMenu : DebugMenu {
    override val isEnabled: Boolean = false

    @Composable
    override fun Content(context: DebugMenuContext, onDismiss: () -> Unit) = Unit
}

val LocalDebugMenu = staticCompositionLocalOf<DebugMenu> { NoOpDebugMenu }
