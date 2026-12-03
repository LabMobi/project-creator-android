package mobi.lab.sample.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import mobi.lab.sample.common.debug.DebugMenu
import mobi.lab.sample.debug.ReleaseDebugMenu
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BuildVariantModule {

    @Provides
    @Singleton
    fun provideDebugMenu(): DebugMenu = ReleaseDebugMenu()
}
