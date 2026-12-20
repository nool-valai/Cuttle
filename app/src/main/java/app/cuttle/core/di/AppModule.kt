package app.cuttle.core.di

import android.content.Context
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTierDetector
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDeviceCapabilities(
        @ApplicationContext context: Context,
    ): DeviceCapabilities = DeviceTierDetector.detect(context)
}
