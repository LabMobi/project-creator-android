package mobi.lab.sample.app.common.coroutines

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CoroutinesExtTest {

    @Test
    fun returns_success_when_block_completes() = runTest {
        val result = suspendRunCatching { "ok" }
        assertTrue(result.isSuccess)
        assertEquals("ok", result.getOrNull())
    }

    @Test
    fun returns_failure_when_block_throws_exception() = runTest {
        val expected = IllegalStateException("boom")
        val result = suspendRunCatching { throw expected }
        assertTrue(result.isFailure)
        assertSame(expected, result.exceptionOrNull())
    }

    @Test
    fun rethrows_cancellation_exception() = runTest {
        val cancellation = CancellationException("cancelled")
        val thrown = assertFailsWith<CancellationException> {
            suspendRunCatching { throw cancellation }
        }
        assertSame(cancellation, thrown)
    }

    @Test
    fun rethrows_fatal_error() = runTest {
        val fatal = AssertionError("fatal")
        val thrown = assertFailsWith<AssertionError> {
            suspendRunCatching { throw fatal }
        }
        assertSame(fatal, thrown)
    }
}
