package app.cuttle

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import app.cuttle.core.device.DeviceCapabilities
import app.cuttle.data.extractor.YtDlpExtractor
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CuttleApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var deviceCapabilities: DeviceCapabilities

    @Inject
    lateinit var ytDlpExtractor: YtDlpExtractor

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Warm up yt-dlp & FFmpeg safely off the main thread; errors are captured in initState.
        appScope.launch {
            ytDlpExtractor.ensureInitialized()
        }
    }
}
