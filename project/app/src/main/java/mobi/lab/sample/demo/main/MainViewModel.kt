package mobi.lab.sample.demo.main

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import mobi.lab.mvvm.SingleEvent
import mobi.lab.mvvm.asLiveData
import mobi.lab.sample.common.coroutines.launchSafe
import mobi.lab.sample.domain.usecases.auth.LogoutUseCase
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(private val logoutUseCase: LogoutUseCase) : ViewModel() {

    private val _action = MutableLiveData<SingleEvent<Action>>()
    val action = _action.asLiveData()

    private var logoutJob: Job? = null

    fun onOpenPrototypeClicked() {
        // TODO add proper url here
        _action.value = SingleEvent(Action.OpenWebLink("https://lab.mobi"))
    }

    fun onDebugClicked() {
        _action.value = SingleEvent(Action.OpenDebug)
    }

    fun onLogoutClicked() {
        logoutJob?.cancel()
        logoutJob = launchSafe(
            onError = { error ->
                Timber.e(error, "logout error")
                _action.value = SingleEvent(Action.RestartApplication)
            },
        ) {
            logoutUseCase.execute()
            _action.value = SingleEvent(Action.RestartApplication)
        }
    }

    sealed class Action {
        data class OpenWebLink(val url: String) : Action()
        data object RestartApplication : Action()
        data object OpenDebug : Action()
    }
}
