package com.tunes.track_app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.tunes.track_app.SharedPrefsManager

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF6200EE),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBB86FC),
    onPrimaryContainer = Color(0xFF3700B3),
    secondary = Color(0xFF03DAC5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF00f2ad),
    onSecondaryContainer = Color(0xFF3700B3),
    tertiary = Color(0xFF00f2ad),
    background = LightBackground,
    onBackground = Color(0xFF333333),
    surface = LightSurface,
    onSurface = Color(0xFF333333),
    surfaceVariant = Color(0xFFF5F5F5),
    onSurfaceVariant = Color(0xFFA0A0A0),
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFBB86FC),
    onPrimary = Color(0xFF3700B3),
    primaryContainer = Color(0xFF6200EE),
    onPrimaryContainer = Color(0xFFBB86FC),
    secondary = Color(0xFF00f2ad),
    onSecondary = Color(0xFF3700B3),
    secondaryContainer = Color(0xFF03DAC5),
    onSecondaryContainer = Color(0xFF121212),
    tertiary = Color(0xFF03DAC5),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE0E0E0),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFFA0A0A0),
    error = ErrorRed,
    onError = Color(0xFF121212)
)

@Composable
fun TrackAppTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = SharedPrefsManager.isDarkTheme(context)
    val colorScheme = if (isDark) DarkColorScheme else LightColorScheme

    val activity = LocalContext.current as? Activity
    SideEffect {
        activity?.window?.let { window ->
            val statusBarColor = if (isDark) {
                android.graphics.Color.parseColor("#1A1A2E")
            } else {
                android.graphics.Color.parseColor("#3700B3")
            }
            window.statusBarColor = statusBarColor
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightStatusBars = !isDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TrackAppTypography,
        content = content
    )
}