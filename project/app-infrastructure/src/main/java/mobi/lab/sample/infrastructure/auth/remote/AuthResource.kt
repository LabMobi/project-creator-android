package mobi.lab.sample.infrastructure.auth.remote

import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface AuthResource {

    @Headers("x-api-key: reqres_1dcb793c2f5f4f209661c3c40b30dc46")
    @POST("login")
    suspend fun login(@Body request: ApiLoginRequest): ApiSession
}
