package mobi.lab.sample.infrastructure.common.http

import com.nhaarman.mockitokotlin2.mock
import com.nhaarman.mockitokotlin2.whenever
import kotlinx.coroutines.CancellationException
import mobi.lab.sample.domain.entities.DomainException
import mobi.lab.sample.domain.entities.ErrorCode
import mobi.lab.sample.infrastructure.common.json.MoshiFactory
import mobi.lab.sample.infrastructure.common.json.MoshiJson
import mobi.lab.sample.infrastructure.common.platform.NetworkMonitor
import mobi.lab.sample.infrastructure.common.remote.error.ApiErrorResponseMapper
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.net.UnknownHostException
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class MyErrorTransformerTest {

    private val networkMonitor: NetworkMonitor = mock()
    private val errorMapper = ApiErrorResponseMapper()
    private val json = MoshiJson(MoshiFactory.get())

    private lateinit var transformer: MyErrorTransformer

    @Before
    fun setup() {
        whenever(networkMonitor.isConnected()).thenReturn(true)
        transformer = MyErrorTransformer(networkMonitor, errorMapper, json)
    }

    @Test
    fun passes_cancellation_exception_through_unchanged_even_when_offline() {
        whenever(networkMonitor.isConnected()).thenReturn(false)
        val cancellation = CancellationException("cancelled")

        val result = transformer.transform(cancellation)

        assertSame(cancellation, result)
    }

    @Test
    fun maps_http_403_to_unauthorized_domain_exception() {
        val httpError = httpException(403, """{"error":"forbidden"}""")

        val result = transformer.transform(httpError)

        val domainException = assertIs<DomainException>(result)
        assertEquals(ErrorCode.LOCAL_UNAUTHORIZED, domainException.code)
    }

    @Test
    fun maps_valid_api_error_body_to_domain_exception() {
        val httpError = httpException(
            400,
            """{"httpStatus":400,"httpError":"Bad Request","code":"local-invalid-credentials","message":"Invalid"}""",
        )

        val result = transformer.transform(httpError)

        val domainException = assertIs<DomainException>(result)
        assertEquals(ErrorCode.LOCAL_INVALID_CREDENTIALS, domainException.code)
    }

    @Test
    fun returns_original_http_exception_when_error_body_is_malformed_json() {
        val httpError = httpException(500, "not-valid-json")

        val result = transformer.transform(httpError)

        assertSame(httpError, result)
    }

    @Test
    fun maps_unknown_host_exception_to_no_network_domain_exception() {
        val result = transformer.transform(UnknownHostException("offline"))

        val domainException = assertIs<DomainException>(result)
        assertEquals(ErrorCode.LOCAL_NO_NETWORK, domainException.code)
    }

    @Test
    fun maps_error_to_no_network_when_network_monitor_reports_disconnected() {
        whenever(networkMonitor.isConnected()).thenReturn(false)

        val result = transformer.transform(IllegalStateException("socket failure"))

        val domainException = assertIs<DomainException>(result)
        assertEquals(ErrorCode.LOCAL_NO_NETWORK, domainException.code)
    }

    private fun httpException(code: Int, body: String): HttpException {
        val responseBody = body.toResponseBody("application/json".toMediaType())
        return HttpException(Response.error<String>(code, responseBody))
    }
}
