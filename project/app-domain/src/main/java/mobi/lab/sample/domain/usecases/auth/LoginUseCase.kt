package mobi.lab.sample.domain.usecases.auth

import dagger.Reusable
import kotlinx.coroutines.withContext
import mobi.lab.sample.app.common.coroutines.DispatcherProvider
import mobi.lab.sample.app.common.isStringEmpty
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.domain.entities.Session
import mobi.lab.sample.domain.gateway.AuthGateway
import javax.inject.Inject

@Reusable
class LoginUseCase @Inject constructor(
    private val gw: AuthGateway,
    private val saveSessionUseCase: SaveSessionUseCase,
    private val dispatchers: DispatcherProvider,
) {
    suspend fun execute(email: String, password: String): Session {
        if (isStringEmpty(email) || isStringEmpty(password)) {
            throw DomainException(ErrorCode.LOCAL_INVALID_CREDENTIALS)
        }
        // Just a local trick to allow error handling tests
        val magicWord = "test"
        val requestEmail: String
        val requestPassword: String
        if (email.contains(magicWord) || password.contains(magicWord)) {
            requestEmail = ""
            requestPassword = ""
        } else {
            requestEmail = "eve.holt@reqres.in"
            requestPassword = "cityslicka"
        }
        val session = gw.login(requestEmail, requestPassword)
        withContext(dispatchers.io) {
            saveSessionUseCase.execute(session)
        }
        return session
    }
}
