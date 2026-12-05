package io.github.vicariusagent.pollux.designsystem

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

enum class ThemeMode(val label: String) { Light("Light"), Dark("Dark"), System("System") }

private val PolluxLight = lightColorScheme(
    primary = Color(0xFF303B63),
    onPrimary = Color.White,
    secondary = Color(0xFF56658E),
    onSecondary = Color.White,
    tertiary = Color(0xFF8A5B20),
    background = Color(0xFFF6F5F1),
    surface = Color(0xFFF6F5F1),
    surfaceVariant = Color(0xFFE8E7E2)
)

private val PolluxDark = darkColorScheme(
    primary = Color(0xFFA9B9E8),
    onPrimary = Color(0xFF19213F),
    secondary = Color(0xFFBAC7EE),
    onSecondary = Color(0xFF252F50),
    tertiary = Color(0xFFE6B96B),
    background = Color(0xFF292C32),
    surface = Color(0xFF292C32),
    surfaceVariant = Color(0xFF41454E)
)

@Composable
fun PolluxTheme(
    mode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark -> dynamicDarkColorScheme(context)
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(context)
        dark -> PolluxDark
        else -> PolluxLight
    }
    MaterialTheme(colorScheme = colors, content = content)
}
