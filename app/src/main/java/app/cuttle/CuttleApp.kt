package app.cuttle

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.core.device.DeviceTierDetector
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CuttleApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    lateinit var deviceCapabilities: DeviceCapabilities
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Detect API 33+ high-RAM capabilities once at startup for shader vs fallback rendering.
        deviceCapabilities = DeviceTierDetector.detect(this)
    }
}
