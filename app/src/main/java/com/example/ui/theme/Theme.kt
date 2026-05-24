package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = CyberTeal,
    secondary = CyberBlue,
    tertiary = CyberPink,
    background = CyberDark,
    surface = CyberCard,
    onBackground = CyberLight,
    onSurface = CyberLight
  )

private val LightColorScheme =
  darkColorScheme( // Force dark theme on light mode too, because a next-gen robot interface is best in sci-fi dark theme!
    primary = CyberTeal,
    secondary = CyberBlue,
    tertiary = CyberPink,
    background = CyberDark,
    surface = CyberCard,
    onBackground = CyberLight,
    onSurface = CyberLight
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  // Dynamic color is available on Android 12+
  dynamicColor: Boolean = true,
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
