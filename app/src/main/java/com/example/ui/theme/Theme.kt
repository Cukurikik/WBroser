package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.customization.domain.UiFontChoice

private val DarkColorScheme = darkColorScheme(
    primary = WbBluePrimaryDark,
    onPrimary = WbBlueOnPrimaryDark,
    primaryContainer = WbBluePrimaryContainerDark,
    onPrimaryContainer = WbBlueOnPrimaryContainerDark,
    secondary = WbCyanSecondaryDark,
    onSecondary = WbCyanOnSecondaryDark,
    secondaryContainer = WbCyanSecondaryContainerDark,
    onSecondaryContainer = WbCyanOnSecondaryContainerDark,
    tertiary = WbVioletTertiaryDark,
    onTertiary = WbVioletOnTertiaryDark,
    tertiaryContainer = WbVioletTertiaryContainerDark,
    onTertiaryContainer = WbVioletOnTertiaryContainerDark,
    background = WbDarkBackground,
    onBackground = WbDarkOnSurface,
    surface = WbDarkSurface,
    onSurface = WbDarkOnSurface,
    surfaceVariant = WbDarkSurfaceVariant,
    onSurfaceVariant = WbDarkOnSurfaceVariant,
    surfaceContainerLowest = WbDarkSurfaceLowest,
    surfaceContainerLow = WbDarkSurfaceLow,
    surfaceContainer = WbDarkSurfaceContainer,
    surfaceContainerHigh = WbDarkSurfaceHigh,
    surfaceContainerHighest = WbDarkSurfaceHighest,
    outline = WbDarkOutline,
    outlineVariant = WbDarkOutlineVariant,
    error = WbDanger
)

private val LightColorScheme = lightColorScheme(
    primary = WbBluePrimary,
    onPrimary = WbBlueOnPrimary,
    primaryContainer = WbBluePrimaryContainer,
    onPrimaryContainer = WbBlueOnPrimaryContainer,
    secondary = WbCyanSecondary,
    onSecondary = WbCyanOnSecondary,
    secondaryContainer = WbCyanSecondaryContainer,
    onSecondaryContainer = WbCyanOnSecondaryContainer,
    tertiary = WbVioletTertiary,
    onTertiary = WbVioletOnTertiary,
    tertiaryContainer = WbVioletTertiaryContainer,
    onTertiaryContainer = WbVioletOnTertiaryContainer,
    background = WbLightBackground,
    onBackground = WbLightOnSurface,
    surface = WbLightSurface,
    onSurface = WbLightOnSurface,
    surfaceVariant = WbLightSurfaceVariant,
    onSurfaceVariant = WbLightOnSurfaceVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WbLightSurfaceLow,
    surfaceContainer = WbLightSurfaceContainer,
    surfaceContainerHigh = WbLightSurfaceHigh,
    surfaceContainerHighest = WbLightSurfaceHighest,
    outline = WbLightOutline,
    outlineVariant = WbLightOutlineVariant,
    error = WbDanger
)

private val IncognitoColorScheme = DarkColorScheme.copy(
    primary = WbIncognitoAccent,
    onPrimary = Color(0xFF14111A),
    primaryContainer = WbIncognitoBar,
    onPrimaryContainer = Color(0xFFECE6F7),
    secondary = Color(0xFFA99CC7),
    background = WbIncognitoSurface,
    surface = WbIncognitoSurface,
    surfaceContainerLowest = Color(0xFF0A090E),
    surfaceContainerLow = Color(0xFF15131B),
    surfaceContainer = WbIncognitoBar,
    surfaceContainerHigh = Color(0xFF23202D),
    surfaceContainerHighest = Color(0xFF2C2838),
    surfaceVariant = WbIncognitoBar,
    outlineVariant = Color(0xFF2A2635)
)

val WBroserShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WBroserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    incognito: Boolean = false,
    dynamicColor: Boolean = false,
    oledPureBlack: Boolean = false,
    accentColorHex: Long? = null,
    highContrast: Boolean = false,
    cornerRadiusDp: Int = 14,
    uiFontChoice: UiFontChoice = UiFontChoice.PLUS_JAKARTA,
    uiFontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val baseScheme = when {
        incognito -> IncognitoColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val ctx = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val accentedScheme = if (!incognito && accentColorHex != null) {
        val accent = Color(accentColorHex)
        baseScheme.copy(
            secondary = accent,
            secondaryContainer = accent.copy(alpha = if (darkTheme) 0.24f else 0.14f),
            onSecondaryContainer = if (darkTheme) Color(0xFFF4F4F5) else Color(0xFF0D0D0F)
        )
    } else baseScheme

    val oledScheme = if (!incognito && darkTheme && oledPureBlack) {
        accentedScheme.copy(
            background = Color.Black,
            surface = Color(0xFF050506),
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF101012),
            surfaceContainerHigh = Color(0xFF17171B),
            surfaceContainerHighest = Color(0xFF202026),
            surfaceVariant = Color(0xFF121215)
        )
    } else accentedScheme

    val finalScheme = if (highContrast) {
        oledScheme.copy(
            outline = if (darkTheme) Color.White else Color.Black,
            outlineVariant = if (darkTheme) Color.White.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.55f),
            onSurface = if (darkTheme) Color.White else Color.Black,
            onBackground = if (darkTheme) Color.White else Color.Black
        )
    } else oledScheme

    val r = cornerRadiusDp.coerceIn(0, 28)
    val customShapes = Shapes(
        small = RoundedCornerShape((r * 0.65f).dp),
        medium = RoundedCornerShape(r.dp),
        large = RoundedCornerShape((r * 1.45f).coerceAtMost(28f).dp),
        extraLarge = RoundedCornerShape((r * 1.75f).coerceAtMost(32f).dp)
    )

    val fontFamily = when (uiFontChoice) {
        UiFontChoice.PLUS_JAKARTA -> BodyFontFamily
        UiFontChoice.SPACE_GROTESK -> DisplayFontFamily
        UiFontChoice.JETBRAINS_MONO -> MonoFontFamily
    }
    val sc = uiFontScale.coerceIn(0.85f, 1.3f)
    val customTypography = WBroserTypography.copy(
        displayLarge = WBroserTypography.displayLarge.copy(fontSize = WBroserTypography.displayLarge.fontSize * sc),
        headlineLarge = WBroserTypography.headlineLarge.copy(fontSize = WBroserTypography.headlineLarge.fontSize * sc),
        headlineMedium = WBroserTypography.headlineMedium.copy(fontSize = WBroserTypography.headlineMedium.fontSize * sc),
        titleLarge = WBroserTypography.titleLarge.copy(fontFamily = fontFamily, fontSize = WBroserTypography.titleLarge.fontSize * sc),
        titleMedium = WBroserTypography.titleMedium.copy(fontFamily = fontFamily, fontSize = WBroserTypography.titleMedium.fontSize * sc),
        titleSmall = WBroserTypography.titleSmall.copy(fontFamily = fontFamily, fontSize = WBroserTypography.titleSmall.fontSize * sc),
        bodyLarge = WBroserTypography.bodyLarge.copy(fontFamily = fontFamily, fontSize = WBroserTypography.bodyLarge.fontSize * sc),
        bodyMedium = WBroserTypography.bodyMedium.copy(fontFamily = fontFamily, fontSize = WBroserTypography.bodyMedium.fontSize * sc),
        bodySmall = WBroserTypography.bodySmall.copy(fontFamily = fontFamily, fontSize = WBroserTypography.bodySmall.fontSize * sc),
        labelLarge = WBroserTypography.labelLarge.copy(fontFamily = fontFamily, fontSize = WBroserTypography.labelLarge.fontSize * sc),
        labelMedium = WBroserTypography.labelMedium.copy(fontFamily = fontFamily, fontSize = WBroserTypography.labelMedium.fontSize * sc),
        labelSmall = WBroserTypography.labelSmall.copy(fontFamily = fontFamily, fontSize = WBroserTypography.labelSmall.fontSize * sc)
    )

    MaterialTheme(
        colorScheme = finalScheme,
        typography = customTypography,
        shapes = customShapes,
        content = content
    )
}
