package mobi.lab.sample.domain.usecases.auth

import dagger.Reusable
import kotlinx.coroutines.withContext
import mobi.lab.sample.app.common.coroutines.DispatcherProvider
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.storage.SessionStorage
import javax.inject.Inject

@Reusable
class HasValidSessionUseCase @Inject constructor(private val sessionStorage: SessionStorage, private val dispatchers: DispatcherProvider) {

    suspend fun execute() {
        withContext(dispatchers.io) {
            val session = sessionStorage.load()
            if (session == null || !session.isValid()) {
                throw DomainException(ErrorCode.LOCAL_UNAUTHORIZED)
            }
        }
    }
}
