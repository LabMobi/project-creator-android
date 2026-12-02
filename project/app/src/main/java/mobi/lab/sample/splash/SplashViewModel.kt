package mobi.lab.sample.splash

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import mobi.lab.mvvm.SingleEvent
import mobi.lab.mvvm.asLiveData
import mobi.lab.sample.common.coroutines.launchSafe
import mobi.lab.sample.domain.usecases.auth.HasValidSessionUseCase
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(private val checkSessionUseCase: HasValidSessionUseCase) : ViewModel() {

    private val _action = MutableLiveData<SingleEvent<Action>>()
    val action = _action.asLiveData()

    private var checkSessionJob: Job? = null

    init {
        checkSession()
    }

    private fun checkSession() {
        checkSessionJob?.cancel()
        checkSessionJob = launchSafe(
            checkUnauthorized = false,
            onError = { error ->
                Timber.e(error, "checkSession")
                _action.value = SingleEvent(Action.LaunchLogin)
            },
        ) {
            checkSessionUseCase.execute()
            _action.value = SingleEvent(Action.LaunchApplication)
        }
    }

    sealed class Action {
        data object LaunchApplication : Action()
        data object LaunchLogin : Action()
    }
}
