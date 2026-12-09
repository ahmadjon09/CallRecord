package uz.ovozdaftar.app.data.recording

import android.os.Build
import uz.ovozdaftar.app.domain.recording.RecordingStrategyPolicy
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecordingStrategySelector @Inject constructor(
    private val nativeVoiceCall: NativeVoiceCallStrategy,
    private val speakerMic: SpeakerMicStrategy,
) {
    /** The legacy source is a candidate only through API 28; microphone capture requires explicit opt-in. */
    fun candidates(microphoneFallbackAllowed: Boolean): List<RecordingStrategy> =
        RecordingStrategyPolicy.candidateIds(Build.VERSION.SDK_INT, microphoneFallbackAllowed).mapNotNull { id ->
            when (id) {
                NativeVoiceCallStrategy.ID -> nativeVoiceCall
                SpeakerMicStrategy.ID -> speakerMic
                else -> null
            }
        }

    fun selectedId(microphoneFallbackAllowed: Boolean): String =
        candidates(microphoneFallbackAllowed).firstOrNull { it.capability().available }?.id ?: "none"

    fun diagnosticSummary(): List<CaptureCapability> = listOf(
        nativeVoiceCall.capability(),
        speakerMic.capability(),
        CaptureCapability(
            available = false,
            strategyId = "root_shizuku",
            reasonCode = "disabled_by_user",
        ),
    )
}
