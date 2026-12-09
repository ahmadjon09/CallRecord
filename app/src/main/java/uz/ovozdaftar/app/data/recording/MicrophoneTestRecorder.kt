package uz.ovozdaftar.app.data.recording

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MicrophoneTestRecorder @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun recordFiveSeconds() = withContext(Dispatchers.IO) {
        val sample = File.createTempFile("ovoz-mic-test-", ".m4a", context.cacheDir)
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            var isRecording = false
            try {
                recorder.setAudioSource(MediaRecorder.AudioSource.MIC)
                recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                recorder.setAudioEncodingBitRate(64_000)
                recorder.setAudioSamplingRate(44_100)
                recorder.setOutputFile(sample.absolutePath)
                recorder.prepare()
                recorder.start()
                isRecording = true
                delay(TEST_DURATION_MS)
                recorder.stop()
                isRecording = false
                if (sample.length() <= 0L) throw IOException("The microphone test did not produce audio")
            } finally {
                if (isRecording) runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }
        } finally {
            sample.delete()
        }
    }

    companion object {
        private const val TEST_DURATION_MS = 5_000L
    }
}
