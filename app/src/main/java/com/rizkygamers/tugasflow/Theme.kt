package com.rizkygamers.tugasflow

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

private val FallbackLight = lightColorScheme(
    primary = Color(0xFF5B53A6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE3DFFF),
    onPrimaryContainer = Color(0xFF170B60),
    secondary = Color(0xFF5E5C71),
    secondaryContainer = Color(0xFFE4DFF9),
    tertiary = Color(0xFF7B5266),
    tertiaryContainer = Color(0xFFFFD8E9),
    background = Color(0xFFFCF8FF),
    surface = Color(0xFFFCF8FF),
    surfaceVariant = Color(0xFFE5E1EC)
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFFC6C0FF),
    onPrimary = Color(0xFF2C2275),
    primaryContainer = Color(0xFF433B8D),
    onPrimaryContainer = Color(0xFFE3DFFF),
    secondary = Color(0xFFC8C3DC),
    secondaryContainer = Color(0xFF464459),
    tertiary = Color(0xFFECB8CE),
    tertiaryContainer = Color(0xFF613B4E),
    background = Color(0xFF141318),
    surface = Color(0xFF141318),
    surfaceVariant = Color(0xFF47464F)
)

@Composable
fun AlurTugasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> FallbackDark
        else -> FallbackLight
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
