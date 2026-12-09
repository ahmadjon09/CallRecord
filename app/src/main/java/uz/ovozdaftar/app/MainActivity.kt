package uz.ovozdaftar.app

import android.app.KeyguardManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import uz.ovozdaftar.app.ui.OvozDaftarRoot
import uz.ovozdaftar.app.ui.theme.OvozDaftarTheme
import uz.ovozdaftar.app.ui.viewmodel.RootViewModel

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    private val rootViewModel: RootViewModel by viewModels()
    private var appLockEnabled = false
    private var promptActive = false
    private var credentialPending = false
    private var isUnlocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        enableEdgeToEdge()

        setContent {
            val settings = rootViewModel.settings.collectAsStateWithLifecycle().value
            OvozDaftarTheme(themePreference = settings.theme) {
                OvozDaftarRoot(
                    rootViewModel = rootViewModel,
                    initialShortcut = intent?.getStringExtra("shortcut"),
                    isUnlocked = isUnlocked,
                    requestUnlock = ::requestUnlock,
                )
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                rootViewModel.settings.collect { settings ->
                    appLockEnabled = settings.appLockEnabled
                    if (settings.appLockEnabled && !isUnlocked) requestUnlock()
                }
            }
        }
    }

    private fun requestUnlock() {
        if (promptActive || !appLockEnabled) return
        val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL
        } else {
            BiometricManager.Authenticators.BIOMETRIC_STRONG
        }
        val status = BiometricManager.from(this).canAuthenticate(authenticators)
        if (status != BiometricManager.BIOMETRIC_SUCCESS) {
            if (getSystemService(KeyguardManager::class.java).isDeviceSecure) requestDeviceCredential()
            return
        }

        promptActive = true
        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    promptActive = false
                    isUnlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    promptActive = false
                    isUnlocked = false
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                        requestDeviceCredential()
                    }
                }
            },
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.app_lock_prompt_title))
            .setSubtitle(getString(R.string.app_lock_prompt_subtitle))
            .setAllowedAuthenticators(authenticators)
            .apply {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) setNegativeButtonText(getString(R.string.app_lock_use_pin))
            }
            .build()
        prompt.authenticate(promptInfo)
    }

    @Suppress("DEPRECATION")
    private fun requestDeviceCredential() {
        val intent = getSystemService(KeyguardManager::class.java).createConfirmDeviceCredentialIntent(
            getString(R.string.app_lock_prompt_title),
            getString(R.string.app_lock_prompt_subtitle),
        ) ?: return
        promptActive = true
        credentialPending = true
        startActivityForResult(intent, REQUEST_DEVICE_CREDENTIAL)
    }

    @Deprecated("Retained for device credential fallback on API 24–29.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_DEVICE_CREDENTIAL) {
            credentialPending = false
            promptActive = false
            isUnlocked = resultCode == RESULT_OK
        }
    }

    override fun onStop() {
        if (appLockEnabled) {
            isUnlocked = false
            if (!credentialPending) promptActive = false
        }
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    private companion object {
        const val REQUEST_DEVICE_CREDENTIAL = 6012
    }
}
