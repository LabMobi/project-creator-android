package mobi.lab.sample.domain.coroutines

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import mobi.lab.sample.app.common.coroutines.DispatcherProvider

@OptIn(ExperimentalCoroutinesApi::class)
class TestDispatcherProvider(testDispatcher: TestDispatcher = UnconfinedTestDispatcher()) : DispatcherProvider {
    override val main: CoroutineDispatcher = testDispatcher
    override val mainImmediate: CoroutineDispatcher = testDispatcher
    override val io: CoroutineDispatcher = testDispatcher
    override val default: CoroutineDispatcher = testDispatcher
}
