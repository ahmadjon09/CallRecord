package uz.ovozdaftar.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import uz.ovozdaftar.app.data.preferences.UserPreferencesRepository

private val LightColors = lightColorScheme(
    primary = Color(0xFF4D5FD2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E5FF),
    onPrimaryContainer = Color(0xFF111B4B),
    secondary = Color(0xFF246A70),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB8F0ED),
    onSecondaryContainer = Color(0xFF002020),
    background = Color(0xFFF7F8FC),
    surface = Color(0xFFF7F8FC),
    surfaceVariant = Color(0xFFE7E9F1),
    onSurface = Color(0xFF1B1C22),
    onSurfaceVariant = Color(0xFF454751),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB7C2FF),
    onPrimary = Color(0xFF17245F),
    primaryContainer = Color(0xFF33449A),
    onPrimaryContainer = Color(0xFFE0E5FF),
    secondary = Color(0xFF9DD5D2),
    onSecondary = Color(0xFF003737),
    secondaryContainer = Color(0xFF145052),
    onSecondaryContainer = Color(0xFFB8F0ED),
    background = Color(0xFF111318),
    surface = Color(0xFF111318),
    surfaceVariant = Color(0xFF454751),
    onSurface = Color(0xFFE3E2E9),
    onSurfaceVariant = Color(0xFFC5C6D0),
)

@Composable
fun OvozDaftarTheme(
    themePreference: String = UserPreferencesRepository.THEME_SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        UserPreferencesRepository.THEME_LIGHT -> false
        UserPreferencesRepository.THEME_DARK -> true
        else -> systemDark
    }
    val context = LocalContext.current
    val useDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colors = when {
        useDynamic && useDark -> dynamicDarkColorScheme(context)
        useDynamic && !useDark -> dynamicLightColorScheme(context)
        useDark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}
