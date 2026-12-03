package mobi.lab.sample.demo.login

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import mobi.lab.sample.navigation.AppRoute
import mobi.lab.sample.navigation.Navigator

fun EntryProviderScope<NavKey>.loginEntry(navigator: Navigator) {
    entry<AppRoute.Login> {
        LoginRoute(
            onOpenApplication = { navigator.replaceAll(AppRoute.Main) },
        )
    }
}

@Composable
fun LoginRoute(
    onOpenApplication: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state) {
        if (state is LoginViewModel.State.Success) {
            viewModel.onOpenApplicationHandled()
            onOpenApplication()
        }
    }

    LoginScreen(
        state = state,
        onLoginClicked = viewModel::onLoginClicked,
        onErrorDismissed = viewModel::onErrorDismissed,
    )
}
