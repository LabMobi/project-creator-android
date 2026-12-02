package mobi.lab.sample.demo.login

import android.os.Parcelable
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.parcelize.Parcelize
import mobi.lab.mvvm.SingleEvent
import mobi.lab.mvvm.asLiveData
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

    private val _action = MutableLiveData<SingleEvent<Action>>()
    val action = _action.asLiveData()

    private val _state: MutableLiveData<State> = handle.getLiveData(
        STATE_VIEW_MODEL_STATE,
        State.Default,
    )
    val state = _state.asLiveData()

    private var loginJob: Job? = null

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

    private fun onLoginSuccess() {
        _action.value = SingleEvent(Action.OpenApplication)
    }

    private fun onLoginError(error: Throwable) {
        _state.value = State.Error(error.errorCode())
    }

    sealed class State : Parcelable {
        @Parcelize data object Default : State()
        @Parcelize data object Progress : State()
        @Parcelize data class Error(val errorCode: ErrorCode) : State()
    }

    sealed class Action {
        data object OpenApplication : Action()
    }

    companion object {
        private val LOGIN_DELAY = 1.seconds
        const val STATE_VIEW_MODEL_STATE = "state_viewmodel_state"
    }
}
