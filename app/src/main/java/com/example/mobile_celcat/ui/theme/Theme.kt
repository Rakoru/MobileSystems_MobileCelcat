package com.example.mobile_celcat.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color

// CompositionLocal to allow manual theme overrides from the settings toggle
val LocalDarkTheme = compositionLocalOf { false }

// 1. Raw Light & Dark Color Definitions
val CampusBgLight = Color(0xFFF7F6F2)
val CampusBgDark = Color(0xFF1A1916)

val CampusSurfaceLight = Color(0xFFFFFFFF)
val CampusSurfaceDark = Color(0xFF23211D)

val CampusSurface2Light = Color(0xFFF0EFE9)
val CampusSurface2Dark = Color(0xFF242320)

val CampusBorderLight = Color(0xFFE2E0D8)
val CampusBorderDark = Color(0xFFE2E0D8)

val CampusBorder2Light = Color(0xFFC8C6BC)
val CampusBorder2Dark = Color(0xFFC8C6BC)

val CampusTextLight = Color(0xFF1A1916)
val CampusTextDark = Color(0xFFE2E0D8)

val CampusText2Light = Color(0xFF6B6960)
val CampusText2Dark = Color(0xFF6B6960)

val CampusText3Light = Color(0xFF9B9A94)
val CampusText3Dark = Color(0xFF9B9A94)

// 2. Dynamic Composable Aliases (Tied to LocalDarkTheme override)
val CampusBg: Color
    @Composable get() = if (LocalDarkTheme.current) CampusBgDark else CampusBgLight

val CampusSurface: Color
    @Composable get() = if (LocalDarkTheme.current) CampusSurfaceDark else CampusSurfaceLight

val CampusSurface2: Color
    @Composable get() = if (LocalDarkTheme.current) CampusSurface2Dark else CampusSurface2Light

val CampusBorder: Color
    @Composable get() = if (LocalDarkTheme.current) CampusBorderDark else CampusBorderLight

val CampusBorder2: Color
    @Composable get() = if (LocalDarkTheme.current) CampusBorder2Dark else CampusBorder2Light

val CampusText: Color
    @Composable get() = if (LocalDarkTheme.current) CampusTextDark else CampusTextLight

val CampusText2: Color
    @Composable get() = if (LocalDarkTheme.current) CampusText2Dark else CampusText2Light

val CampusText3: Color
    @Composable get() = if (LocalDarkTheme.current) CampusText3Dark else CampusText3Light

// 3. Material 3 Color Schemes
private val LightColorScheme = lightColorScheme(
    primary = CampusTextLight,
    background = CampusBgLight,
    surface = CampusSurfaceLight,
    onBackground = CampusTextLight,
    onSurface = CampusTextLight,
    surfaceVariant = CampusSurface2Light,
    outline = CampusBorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CampusTextDark,
    background = CampusBgDark,
    surface = CampusSurfaceDark,
    onBackground = CampusTextDark,
    onSurface = CampusTextDark,
    surfaceVariant = CampusSurface2Dark,
    outline = CampusBorderDark
)

@Composable
fun Mobile_CelcatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

val CampusGreen = Color(0xFF1D9E75)
val CampusGreenText = Color(0xFF0F6E56)
val CampusGreenBg = Color(0xFFE1F5EE) //Lecture

val CampusAmber = Color(0xFFC07A10)
val CampusAmberText = Color(0xFF825500)
val CampusAmberBg = Color(0xFFFDF3DC) //Project

val CampusRed = Color(0xFFC53030)
val CampusRedText = Color(0xFF8B1F1F)
val CampusRedBg = Color(0xFFFDECEC) //Tutorials

val CampusBlue = Color(0xFF1D4ED8)
val CampusBlueText = Color(0xFF1D4ED8)
val CampusBlueBg = Color(0xFFEFF6FF) //Laboratories

val CampusFuchia = Color(0xFF800080)
val CampusFuchiaText = Color(0xFF4B0052)
val CampusFuchiaBg = Color(0xFFFDF0FF) //Language