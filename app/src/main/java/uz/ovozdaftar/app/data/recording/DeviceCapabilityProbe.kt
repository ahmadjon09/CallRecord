package uz.ovozdaftar.app.data.recording

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.MediaCodecList
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceCapabilityProbe @Inject constructor(
    @ApplicationContext private val context: Context,
    private val selector: RecordingStrategySelector,
    private val preferences: UserPreferencesRepository,
) {
    suspend fun inspect(): DeviceCapabilityReport {
        val settings = preferences.settings.first()
        val audioManager = context.getSystemService(AudioManager::class.java)
        val aacEncoder = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.any { codec ->
                codec.isEncoder && codec.supportedTypes.any { it.equals("audio/mp4a-latm", ignoreCase = true) }
            }
        }.getOrDefault(false)
        val unprocessed = runCatching {
            audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED) == "true"
        }.getOrDefault(false)
        val inputCount = runCatching { audioManager?.getDevices(AudioManager.GET_DEVICES_INPUTS)?.size ?: 0 }.getOrDefault(0)
        val recordPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val phonePermission = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        return DeviceCapabilityReport(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            apiLevel = Build.VERSION.SDK_INT,
            selectedStrategyId = selector.selectedId(settings.speakerMicAllowed),
            strategies = selector.diagnosticSummary(),
            microphonePermissionGranted = recordPermission,
            phoneStatePermissionGranted = phonePermission,
            inputDeviceCount = inputCount,
            aacEncoderAvailable = aacEncoder,
            unprocessedInputAdvertised = unprocessed,
            rootShizukuEnabled = false,
        )
    }
}

data class DeviceCapabilityReport(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val apiLevel: Int,
    val selectedStrategyId: String,
    val strategies: List<CaptureCapability>,
    val microphonePermissionGranted: Boolean,
    val phoneStatePermissionGranted: Boolean,
    val inputDeviceCount: Int,
    val aacEncoderAvailable: Boolean,
    val unprocessedInputAdvertised: Boolean,
    val rootShizukuEnabled: Boolean,
)
