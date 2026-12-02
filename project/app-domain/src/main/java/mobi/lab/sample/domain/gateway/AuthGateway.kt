package mobi.lab.sample.domain.gateway

import mobi.lab.sample.domain.entities.Session

interface AuthGateway {
    suspend fun login(username: String, password: String): Session
}
