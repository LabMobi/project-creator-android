package mobi.lab.sample.domain.usecases.auth

import dagger.Reusable
import kotlinx.coroutines.withContext
import mobi.lab.sample.app.common.coroutines.DispatcherProvider
import javax.inject.Inject

@Reusable
class LogoutUseCase @Inject constructor(private val deleteSessionUseCase: DeleteSessionUseCase, private val dispatchers: DispatcherProvider) {
    suspend fun execute() {
        withContext(dispatchers.io) {
            deleteSessionUseCase.execute()
        }
    }
}
