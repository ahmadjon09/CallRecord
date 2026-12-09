package uz.ovozdaftar.app.data.recording

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.StatFs
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import uz.ovozdaftar.app.data.calls.CallLogRepository
import uz.ovozdaftar.app.data.contacts.ContactsRepository
import uz.ovozdaftar.app.data.local.RecordingDao
import uz.ovozdaftar.app.data.local.RecordingEntity
import uz.ovozdaftar.app.data.preferences.UserSettings
import uz.ovozdaftar.app.domain.phone.PhoneNumberNormalizer
import uz.ovozdaftar.app.domain.recording.CallDirection
import uz.ovozdaftar.app.domain.recording.RecordingFileName
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecordingEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fileStore: RecordingFileStore,
    private val recordingDao: RecordingDao,
    private val strategySelector: RecordingStrategySelector,
    private val callLogRepository: CallLogRepository,
    private val contactsRepository: ContactsRepository,
    private val phoneNormalizer: PhoneNumberNormalizer,
) {
    suspend fun startCallCapture(startedAtMillis: Long, settings: UserSettings): RecordingHandle? = withContext(Dispatchers.IO) {
        if (!settings.autoRecordEnabled) return@withContext null
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return@withContext null
        }
        if (availableStorageBytes() < MINIMUM_FREE_BYTES) return@withContext null

        val candidates = strategySelector.candidates(settings.speakerMicAllowed)
        for (strategy in candidates) {
            if (!strategy.capability().available) continue
            val filename = RecordingFileName.create(null, null, CallDirection.UNKNOWN, Date(startedAtMillis))
            val output = try {
                fileStore.createPending(filename)
            } catch (_: Exception) {
                continue
            }
            val capture = try {
                strategy.start(output, RecorderOptions(settings.audioBitrate, settings.noiseReduction, settings.automaticGain))
            } catch (cancelled: CancellationException) {
                output.discard()
                throw cancelled
            } catch (_: Exception) {
                continue
            }
            val entity = RecordingEntity(
                callKey = "${startedAtMillis}_${System.nanoTime()}",
                displayName = "",
                phoneE164 = "",
                phoneSearch = "",
                startedAtEpochMillis = startedAtMillis,
                durationSeconds = 0,
                direction = CallDirection.UNKNOWN.name,
                mediaUri = capture.outputUri,
                isFinalized = false,
                captureStrategy = strategy.id,
                qualityWarning = if (strategy.id == NativeVoiceCallStrategy.ID) {
                    QUALITY_WARNING_LEGACY_NATIVE_UNVERIFIED
                } else {
                    QUALITY_WARNING_MICROPHONE
                },
            )
            val id = try {
                recordingDao.insert(entity)
            } catch (cancelled: CancellationException) {
                capture.discard()
                throw cancelled
            } catch (_: Exception) {
                capture.discard()
                return@withContext null
            }
            return@withContext RecordingHandle(id, startedAtMillis, capture)
        }
        null
    }

    suspend fun finishCallCapture(handle: RecordingHandle, endedAtMillis: Long = System.currentTimeMillis()): RecordingEntity? =
        withContext(Dispatchers.IO) {
            val durationSeconds = ((endedAtMillis - handle.startedAtMillis).coerceAtLeast(0L) / 1_000L)
            val original = recordingDao.getById(handle.recordingId) ?: run {
                val orphanUri = runCatching { handle.capture.finish() }.getOrNull()
                orphanUri?.let(fileStore::delete)
                return@withContext null
            }

            val mediaUri = try {
                handle.capture.finish()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                recordingDao.finalizeRecording(handle.recordingId, durationSeconds, false)
                return@withContext original.copy(durationSeconds = durationSeconds, isFinalized = false)
            }
            if (durationSeconds < MINIMUM_DURATION_SECONDS) {
                if (fileStore.delete(mediaUri)) {
                    recordingDao.deleteById(handle.recordingId)
                } else {
                    recordingDao.finalizeRecording(handle.recordingId, durationSeconds, false)
                }
                return@withContext null
            }

            val call = callLogRepository.latestSince(handle.startedAtMillis)
            val number = call?.number.orEmpty()
            val normalized = phoneNormalizer.normalize(number, detectedRegion())
            val displayName = call?.cachedName?.takeIf(String::isNotBlank)
                ?: contactsRepository.findDisplayName(number)
                ?: number
            val direction = call?.direction ?: CallDirection.UNKNOWN
            val warning = when (original.captureStrategy) {
                NativeVoiceCallStrategy.ID -> QUALITY_WARNING_LEGACY_NATIVE_UNVERIFIED
                else -> QUALITY_WARNING_MICROPHONE
            }
            val properName = RecordingFileName.create(displayName, number, direction, Date(handle.startedAtMillis))
            val renamedUri = runCatching { fileStore.rename(mediaUri, properName) }.getOrDefault(mediaUri)
            recordingDao.updateCallMetadata(
                id = handle.recordingId,
                displayName = displayName,
                phoneE164 = normalized.e164,
                phoneSearch = normalized.searchDigits,
                direction = direction.name,
                mediaUri = renamedUri,
                qualityWarning = warning,
            )
            recordingDao.finalizeRecording(handle.recordingId, durationSeconds, true)
            recordingDao.getById(handle.recordingId)
        }

    private fun availableStorageBytes(): Long = runCatching {
        StatFs(context.filesDir.absolutePath).availableBytes
    }.getOrDefault(0L)

    private fun detectedRegion(): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) {
            return PhoneNumberNormalizer.DEFAULT_REGION
        }
        return runCatching {
            val telephonyManager = context.getSystemService(TelephonyManager::class.java)
            telephonyManager?.simCountryIso?.takeIf { it.length == 2 }?.uppercase(Locale.ROOT) ?: PhoneNumberNormalizer.DEFAULT_REGION
        }.getOrDefault(PhoneNumberNormalizer.DEFAULT_REGION)
    }

    companion object {
        const val MINIMUM_DURATION_SECONDS = 3L
        const val MINIMUM_FREE_BYTES = 32L * 1024L * 1024L
        const val QUALITY_WARNING_MICROPHONE = "microphone_acoustic_capture"
        const val QUALITY_WARNING_LEGACY_NATIVE_UNVERIFIED = "legacy_native_unverified"
    }
}

data class RecordingHandle(
    val recordingId: Long,
    val startedAtMillis: Long,
    val capture: ActiveCapture,
)
