package com.amdbuysell.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Brand = Color(0xFF0B7A75)
private val Accent = Color(0xFFFFB300)

private val Light = lightColorScheme(primary = Brand, secondary = Accent, tertiary = Color(0xFF23E5DB))
private val Dark = darkColorScheme(primary = Color(0xFF4FD6CE), secondary = Accent)

@Composable
fun AmdBuySellTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scheme = when {
        Build.VERSION.SDK_INT >= 31 && false -> if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> Dark
        else -> Light
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
