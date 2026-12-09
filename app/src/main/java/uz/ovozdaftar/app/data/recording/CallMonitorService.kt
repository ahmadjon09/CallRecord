package uz.ovozdaftar.app.data.recording

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.ovozdaftar.app.MainActivity
import uz.ovozdaftar.app.R
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository
import javax.inject.Inject

/** User-started, visible call-state monitor. The microphone starts only after explicit opt-in and permission. */
@AndroidEntryPoint
class CallMonitorService : Service() {
    @Inject lateinit var preferences: UserPreferencesRepository
    @Inject lateinit var recordingEngine: RecordingEngine

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val captureMutex = Mutex()
    private var telephonyManager: TelephonyManager? = null
    private var telephonyCallback: TelephonyCallback? = null
    private var legacyListener: PhoneStateListener? = null
    @Volatile private var activeCapture: RecordingHandle? = null
    @Volatile private var previousCallState: Int = TelephonyManager.CALL_STATE_IDLE
    @Volatile private var callActive = false
    @Volatile private var monitoring = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_RECORDING -> stopCurrentCapture(callEnded = false)
            ACTION_STOP_MONITORING -> stopMonitoring()
            ACTION_START, null -> startMonitoring()
            else -> startMonitoring()
        }
        return START_NOT_STICKY
    }

    private fun startMonitoring() {
        if (monitoring) return
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        val hasPhoneState = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
        if (!hasMic || !hasPhoneState) {
            serviceScope.launch { preferences.setMonitoringEnabled(false) }
            stopSelf()
            return
        }

        try {
            val notification = buildNotification(recording = false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
                )
            } else {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, 0)
            }
            telephonyManager = getSystemService(TelephonyManager::class.java)
            registerCallStateListener()
            monitoring = true
            previousCallState = telephonyManager?.callState ?: TelephonyManager.CALL_STATE_IDLE
            callActive = previousCallState == TelephonyManager.CALL_STATE_OFFHOOK
            serviceScope.launch {
                preferences.setMonitoringEnabled(true)
                if (callActive) startCaptureIfAllowed()
            }
        } catch (_: SecurityException) {
            stopMonitoring()
        } catch (_: IllegalStateException) {
            stopMonitoring()
        }
    }

    private fun registerCallStateListener() {
        val manager = telephonyManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val callback = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) = onCallState(state)
            }
            telephonyCallback = callback
            manager.registerTelephonyCallback(mainExecutor, callback)
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated by Android; retained for API 24-30 compatibility.")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) = onCallState(state)
            }
            legacyListener = listener
            @Suppress("DEPRECATION")
            manager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE)
        }
    }

    private fun onCallState(state: Int) {
        val oldState = previousCallState
        previousCallState = state
        when {
            state == TelephonyManager.CALL_STATE_OFFHOOK && oldState != TelephonyManager.CALL_STATE_OFFHOOK -> {
                callActive = true
                startCaptureIfAllowed()
            }
            state == TelephonyManager.CALL_STATE_IDLE && oldState != TelephonyManager.CALL_STATE_IDLE -> {
                callActive = false
                stopCurrentCapture(callEnded = true)
            }
        }
    }

    private fun startCaptureIfAllowed() {
        if (!monitoring || !callActive) return
        serviceScope.launch {
            captureMutex.withLock {
                if (!monitoring || !callActive || activeCapture != null) return@withLock
                val settings = preferences.settings.first()
                if (!settings.monitoringEnabled || !settings.autoRecordEnabled) return@withLock
                val startedAt = System.currentTimeMillis()
                val capture = runCatching { recordingEngine.startCallCapture(startedAt, settings) }.getOrNull()
                if (capture == null) {
                    updateNotification(recording = false)
                } else if (!monitoring || !callActive) {
                    runCatching { recordingEngine.finishCallCapture(capture) }
                    updateNotification(recording = false)
                } else {
                    activeCapture = capture
                    updateNotification(recording = true)
                }
            }
        }
    }

    private fun stopCurrentCapture(callEnded: Boolean) {
        if (callEnded) callActive = false
        serviceScope.launch {
            captureMutex.withLock {
                val capture = activeCapture
                activeCapture = null
                if (capture != null) runCatching { recordingEngine.finishCallCapture(capture) }
                if (monitoring) updateNotification(recording = false)
            }
        }
    }

    private fun stopMonitoring() {
        monitoring = false
        callActive = false
        unregisterCallStateListener()
        serviceScope.launch {
            captureMutex.withLock {
                val capture = activeCapture
                activeCapture = null
                if (capture != null) runCatching { recordingEngine.finishCallCapture(capture) }
                preferences.setMonitoringEnabled(false)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun unregisterCallStateListener() {
        val manager = telephonyManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            telephonyCallback?.let { callback -> runCatching { manager.unregisterTelephonyCallback(callback) } }
            telephonyCallback = null
        } else {
            legacyListener?.let { listener ->
                @Suppress("DEPRECATION")
                manager.listen(listener, PhoneStateListener.LISTEN_NONE)
            }
            legacyListener = null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { description = getString(R.string.notification_channel_description) }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(recording: Boolean): android.app.Notification {
        val openApp = PendingIntent.getActivity(
            this,
            REQUEST_OPEN_APP,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag(),
        )
        val stopAction = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, CallMonitorService::class.java).setAction(if (recording) ACTION_STOP_RECORDING else ACTION_STOP_MONITORING),
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag(),
        )
        val title = if (recording) getString(R.string.notification_recording_title) else getString(R.string.notification_monitor_title)
        val body = if (recording) getString(R.string.notification_recording_body) else getString(R.string.notification_monitor_body)
        val actionTitle = if (recording) getString(R.string.stop_recording) else getString(R.string.stop_monitoring)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openApp)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(R.drawable.ic_notification, actionTitle, stopAction)
            .build()
    }

    private fun updateNotification(recording: Boolean) {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(recording))
    }

    private fun immutableFlag(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

    override fun onDestroy() {
        monitoring = false
        callActive = false
        unregisterCallStateListener()
        val capture = activeCapture
        activeCapture = null
        runCatching {
            runBlocking(Dispatchers.IO) {
                try {
                    capture?.let { recordingEngine.finishCallCapture(it) }
                } finally {
                    preferences.setMonitoringEnabled(false)
                }
            }
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "uz.ovozdaftar.app.action.START_MONITORING"
        const val ACTION_STOP_RECORDING = "uz.ovozdaftar.app.action.STOP_RECORDING"
        const val ACTION_STOP_MONITORING = "uz.ovozdaftar.app.action.STOP_MONITORING"
        private const val CHANNEL_ID = "call_monitor"
        private const val NOTIFICATION_ID = 2301
        private const val REQUEST_OPEN_APP = 2302
        private const val REQUEST_STOP = 2303
    }
}
