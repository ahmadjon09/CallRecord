package uz.ovozdaftar.app.data.recording

import android.content.Context
import android.media.MediaRecorder
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

interface RecordingStrategy {
    val id: String
    fun capability(): CaptureCapability

    @Throws(IOException::class, SecurityException::class)
    fun start(output: RecordingOutput, options: RecorderOptions): ActiveCapture
}

/** Diagnostic tokens only; presentation is always localized by the UI. */
data class CaptureCapability(
    val available: Boolean,
    val strategyId: String,
    val reasonCode: String,
)

data class RecorderOptions(
    val bitrate: Int = 64_000,
    val noiseReduction: Boolean = true,
    val automaticGain: Boolean = true,
)

interface ActiveCapture {
    val outputUri: String
    fun finish(): String
    fun discard()
}

@Singleton
class NativeVoiceCallStrategy @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecordingStrategy {
    override val id: String = ID

    override fun capability(): CaptureCapability = if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
        CaptureCapability(available = true, strategyId = ID, reasonCode = "legacy_candidate")
    } else {
        CaptureCapability(available = false, strategyId = ID, reasonCode = "protected_call_audio")
    }

    override fun start(output: RecordingOutput, options: RecorderOptions): ActiveCapture {
        if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
            output.discard()
            throw SecurityException("VOICE_CALL is protected from ordinary third-party apps on this Android version")
        }
        return MediaRecorderCapture.start(context, output, MediaRecorder.AudioSource.VOICE_CALL, options)
    }

    companion object {
        const val ID = "native_voice_call"
    }
}

@Singleton
class SpeakerMicStrategy @Inject constructor(
    @ApplicationContext private val context: Context,
) : RecordingStrategy {
    override val id: String = ID

    override fun capability(): CaptureCapability = CaptureCapability(
        available = true,
        strategyId = ID,
        reasonCode = "microphone_acoustic_only",
    )

    override fun start(output: RecordingOutput, options: RecorderOptions): ActiveCapture =
        MediaRecorderCapture.start(context, output, MediaRecorder.AudioSource.MIC, options)

    companion object {
        const val ID = "speaker_mic"
    }
}

/** Uses the actual microphone only; it never claims to capture protected digital call downlink audio. */
private object MediaRecorderCapture {
    fun start(
        context: Context,
        output: RecordingOutput,
        source: Int,
        options: RecorderOptions,
    ): ActiveCapture {
        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        var noiseSuppressor: NoiseSuppressor? = null
        var automaticGainControl: AutomaticGainControl? = null
        try {
            recorder.setAudioSource(source)
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            recorder.setAudioEncodingBitRate(options.bitrate.coerceIn(32_000, 128_000))
            recorder.setAudioSamplingRate(44_100)
            recorder.setOutputFile(output.fileDescriptor)
            recorder.prepare()
            if (options.noiseReduction && NoiseSuppressor.isAvailable()) {
                noiseSuppressor = runCatching {
                    NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                }.getOrNull()
            }
            if (options.automaticGain && AutomaticGainControl.isAvailable()) {
                automaticGainControl = runCatching {
                    AutomaticGainControl.create(recorder.audioSessionId)?.apply { enabled = true }
                }.getOrNull()
            }
            recorder.start()
            return MediaRecorderActiveCapture(recorder, output, noiseSuppressor, automaticGainControl)
        } catch (error: Throwable) {
            runCatching { noiseSuppressor?.release() }
            runCatching { automaticGainControl?.release() }
            runCatching { recorder.release() }
            output.discard()
            throw error
        }
    }
}

private class MediaRecorderActiveCapture(
    private val recorder: MediaRecorder,
    private val output: RecordingOutput,
    private val noiseSuppressor: NoiseSuppressor?,
    private val automaticGainControl: AutomaticGainControl?,
) : ActiveCapture {
    override val outputUri: String = output.uri.toString()
    private var completed = false

    override fun finish(): String {
        check(!completed) { "Capture has already been closed" }
        completed = true
        try {
            recorder.stop()
            recorder.reset()
            recorder.release()
            noiseSuppressor?.release()
            automaticGainControl?.release()
            return output.publish().toString()
        } catch (error: Throwable) {
            runCatching { recorder.release() }
            runCatching { noiseSuppressor?.release() }
            runCatching { automaticGainControl?.release() }
            runCatching { output.discard() }
            throw error
        }
    }

    override fun discard() {
        if (completed) return
        completed = true
        runCatching { recorder.stop() }
        runCatching { recorder.reset() }
        runCatching { recorder.release() }
        runCatching { noiseSuppressor?.release() }
        runCatching { automaticGainControl?.release() }
        output.discard()
    }
}
