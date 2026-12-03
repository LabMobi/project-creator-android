package mobi.lab.sample.demo.login

import android.os.Parcelable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.parcelize.Parcelize
import mobi.lab.sample.common.coroutines.launchSafe
import mobi.lab.sample.common.util.errorCode
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.usecases.auth.LoginUseCase
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/**
 * A ViewModel that uses a SavedStateHandle. HiltViewModel knows how to inject
 * the SavedStateHandle into the constructor without assisted injection.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(handle: SavedStateHandle, private val loginUseCase: LoginUseCase) : ViewModel() {

    private val _state: MutableStateFlow<State> = handle.getMutableStateFlow(
        STATE_VIEW_MODEL_STATE,
        State.Default,
    )
    val state: StateFlow<State> = _state.asStateFlow()

    private var loginJob: Job? = null

    init {
        if (_state.value is State.Progress) {
            _state.value = State.Default
        }
    }

    fun onLoginClicked(email: String, password: String) {
        _state.value = State.Progress
        loginJob?.cancel()
        loginJob = launchSafe(
            onError = ::onLoginError,
        ) {
            delay(LOGIN_DELAY) // Small delay to demo progress UX
            loginUseCase.execute(email, password)
            onLoginSuccess()
        }
    }

    fun onOpenApplicationHandled() {
        _state.update { currentState ->
            if (currentState is State.Success) State.Default else currentState
        }
    }

    fun onErrorDismissed() {
        _state.update { currentState ->
            if (currentState is State.Error) State.Default else currentState
        }
    }

    private fun onLoginSuccess() {
        _state.value = State.Success
    }

    private fun onLoginError(error: Throwable) {
        _state.value = State.Error(error.errorCode())
    }

    sealed class State : Parcelable {
        @Parcelize data object Default : State()
        @Parcelize data object Progress : State()
        @Parcelize data class Error(val errorCode: ErrorCode) : State()
        @Parcelize data object Success : State()
    }

    companion object {
        private val LOGIN_DELAY = 1.seconds
        const val STATE_VIEW_MODEL_STATE = "state_viewmodel_state"
    }
}
