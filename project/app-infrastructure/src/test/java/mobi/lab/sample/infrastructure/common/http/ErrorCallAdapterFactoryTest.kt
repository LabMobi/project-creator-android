package mobi.lab.sample.infrastructure.common.http

import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.infrastructure.auth.remote.ApiSession
import mobi.lab.sample.infrastructure.common.json.MoshiFactory
import mobi.lab.sample.infrastructure.common.json.MoshiJson
import mobi.lab.sample.infrastructure.common.platform.NetworkMonitor
import mobi.lab.sample.infrastructure.common.remote.error.ApiErrorResponseMapper
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Timeout
import org.junit.Before
import org.junit.Test
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import java.io.IOException
import java.net.UnknownHostException
import kotlin.reflect.KClass
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import okhttp3.Response as OkHttpResponse

class ErrorCallAdapterFactoryTest {

    private interface TestApi {
        @GET("session")
        suspend fun fetchSession(): ApiSession

        @GET("session")
        suspend fun fetchSessionResponse(): Response<ApiSession>
    }

    private val networkMonitor: NetworkMonitor = mock()
    private lateinit var errorTransformer: MyErrorTransformer

    @Before
    fun setup() {
        whenever(networkMonitor.isConnected()).thenReturn(true)
        errorTransformer = MyErrorTransformer(
            networkMonitor = networkMonitor,
            errorMapper = ApiErrorResponseMapper(),
            json = MoshiJson(MoshiFactory.get()),
        )
    }

    @Test
    fun returns_parsed_body_on_successful_response() = runTest {
        val api = createApi(
            FakeCallFactory { request ->
                FakeCall.success(request, 200, """{"token":"abc"}""")
            },
        )

        val session = api.fetchSession()

        assertEquals("abc", session.token)
    }

    @Test
    fun transforms_http_403_into_unauthorized_domain_exception() = runTest {
        val api = createApi(
            FakeCallFactory { request ->
                FakeCall.success(request, 403, """{"error":"forbidden"}""")
            },
        )

        val error = assertFailsWith<DomainException> {
            api.fetchSession()
        }

        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, error.code)
    }

    @Test
    fun transforms_network_failure_into_no_network_domain_exception() = runTest {
        val api = createApi(
            FakeCallFactory { request ->
                FakeCall.failure(request, UnknownHostException("no internet"))
            },
        )

        val error = assertFailsWith<DomainException> {
            api.fetchSession()
        }

        assertEquals(ErrorCode.LOCAL_NO_NETWORK, error.code)
    }

    @Test
    fun preserves_unsuccessful_response_when_endpoint_returns_retrofit_response() = runTest {
        val api = createApi(
            FakeCallFactory { request ->
                FakeCall.success(request, 403, """{"error":"forbidden"}""")
            },
        )

        val response = api.fetchSessionResponse()

        assertFalse(response.isSuccessful)
        assertEquals(403, response.code())
    }

    @Test
    fun cancellation_cancels_call_and_does_not_transform_into_network_error() = runTest {
        whenever(networkMonitor.isConnected()).thenReturn(false)
        val started = CompletableDeferred<Unit>()
        var cancelledCall: FakeCall? = null
        val api = createApi(
            FakeCallFactory { request ->
                FakeCall.pending(request, onEnqueue = { started.complete(Unit) }).also {
                    cancelledCall = it
                }
            },
        )

        var caughtError: Throwable? = null
        val job = launch {
            try {
                api.fetchSession()
            } catch (error: Throwable) {
                caughtError = error
                throw error
            }
        }
        started.await()
        job.cancel()
        job.join()

        assertTrue(cancelledCall?.isCanceled() == true)
        assertTrue(caughtError is CancellationException)
    }

    private fun createApi(callFactory: Call.Factory): TestApi = Retrofit.Builder()
        .validateEagerly(true)
        .baseUrl("https://example.com/")
        .callFactory(callFactory)
        .addConverterFactory(MoshiConverterFactory.create(MoshiFactory.get()))
        .addCallAdapterFactory(ErrorCallAdapterFactory.create(errorTransformer))
        .build()
        .create(TestApi::class.java)

    private class FakeCallFactory(private val provider: (Request) -> Call) : Call.Factory {
        override fun newCall(request: Request): Call = provider(request)
    }

    private class FakeCall private constructor(
        private val request: Request,
        private val response: OkHttpResponse? = null,
        private val failure: IOException? = null,
        private val onEnqueue: (() -> Unit)? = null,
    ) : Call {

        @Volatile private var executed = false
        @Volatile private var canceled = false
        private var pendingCallback: Callback? = null

        override fun request(): Request = request

        override fun execute(): OkHttpResponse {
            executed = true
            failure?.let { throw it }
            return checkNotNull(response)
        }

        override fun enqueue(responseCallback: Callback) {
            executed = true
            onEnqueue?.invoke()
            when {
                failure != null -> responseCallback.onFailure(this, failure)
                response != null -> responseCallback.onResponse(this, response)
                else -> pendingCallback = responseCallback
            }
        }

        override fun cancel() {
            canceled = true
            pendingCallback?.onFailure(this, IOException("Canceled"))
        }

        override fun isExecuted(): Boolean = executed

        override fun isCanceled(): Boolean = canceled

        override fun timeout(): Timeout = Timeout.NONE

        override fun clone(): Call = FakeCall(request, response, failure, onEnqueue)

        override fun <T : Any> tag(type: KClass<T>): T? = null

        override fun <T> tag(type: Class<out T>): T? = null

        override fun <T : Any> tag(type: KClass<T>, computeIfAbsent: () -> T): T = computeIfAbsent()

        override fun <T : Any> tag(type: Class<T>, computeIfAbsent: () -> T): T = computeIfAbsent()

        companion object {
            fun success(request: Request, code: Int, body: String): FakeCall {
                val okHttpResponse = OkHttpResponse.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("HTTP $code")
                    .body(body.toResponseBody("application/json".toMediaType()))
                    .build()
                return FakeCall(request = request, response = okHttpResponse)
            }

            fun failure(request: Request, error: IOException): FakeCall = FakeCall(request = request, failure = error)

            fun pending(request: Request, onEnqueue: () -> Unit): FakeCall = FakeCall(request = request, onEnqueue = onEnqueue)
        }
    }
}
