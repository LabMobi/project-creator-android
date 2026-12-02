package mobi.lab.sample.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import mobi.lab.sample.app.common.coroutines.DefaultDispatcherProvider
import mobi.lab.sample.app.common.coroutines.DispatcherProvider
import mobi.lab.sample.common.coroutines.CoroutineErrorHandler
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Qualifier for an application-scoped [CoroutineScope] backed by [SupervisorJob].
 * Prefer injecting this scope over using `GlobalScope` for work that should outlive a screen.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/**
 * Coroutine dispatchers and scopes live in a dedicated module so instrumentation/UI tests can
 * easily replace them via `@TestInstallIn` or `@UninstallModules`.
 */
@Module
@InstallIn(SingletonComponent::class)
object CoroutinesModule {

    @Provides
    @Singleton
    fun provideDispatcherProvider(): DispatcherProvider = DefaultDispatcherProvider()

    @Provides
    @Singleton
    fun provideCoroutineExceptionHandler(): CoroutineExceptionHandler = CoroutineErrorHandler.exceptionHandler

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(
        dispatchers: DispatcherProvider,
        exceptionHandler: CoroutineExceptionHandler,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + dispatchers.default + exceptionHandler)
}
