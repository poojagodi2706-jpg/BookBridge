package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppThemeMode

private val BookBridgeLightScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

private val BookBridgeDarkScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val BookBridgeEyeScheme = lightColorScheme(
    primary = EyePrimary,
    onPrimary = EyeOnPrimary,
    primaryContainer = EyePrimaryContainer,
    onPrimaryContainer = EyeOnPrimaryContainer,
    secondary = EyeSecondary,
    onSecondary = EyeOnSecondary,
    secondaryContainer = EyeSecondaryContainer,
    onSecondaryContainer = EyeOnSecondaryContainer,
    tertiary = EyeTertiary,
    onTertiary = EyeOnTertiary,
    background = EyeBackground,
    onBackground = EyeOnBackground,
    surface = EyeSurface,
    onSurface = EyeOnSurface,
    surfaceVariant = EyeSurfaceVariant,
    onSurfaceVariant = EyeOnSurfaceVariant,
    outline = EyeOutline,
    outlineVariant = EyeOutlineVariant
)

@Immutable
data class BookBridgeExtraColors(
    val themeMode: AppThemeMode,
    val backgroundDrawableRes: Int,
    val backdropScrim: Color,
    val cardGlassSurface: Color,
    val readerPaperBg: Color,
    val readerPaperText: Color,
    val statusAvailableBg: Color,
    val statusAvailableText: Color,
    val statusRequestedBg: Color,
    val statusRequestedText: Color,
    val statusAcceptedBg: Color,
    val statusAcceptedText: Color,
    val statusCompletedBg: Color,
    val statusCompletedText: Color,
    val statusRejectedBg: Color,
    val statusRejectedText: Color
)

val LocalBookBridgeColors = staticCompositionLocalOf {
    BookBridgeExtraColors(
        themeMode = AppThemeMode.LIGHT,
        backgroundDrawableRes = R.drawable.img_library_light,
        backdropScrim = LightBackground.copy(alpha = 0.88f),
        cardGlassSurface = LightSurface.copy(alpha = 0.94f),
        readerPaperBg = EyeBackground,
        readerPaperText = EyeOnBackground,
        statusAvailableBg = StatusAvailableBgLight,
        statusAvailableText = StatusAvailableTextLight,
        statusRequestedBg = StatusRequestedBgLight,
        statusRequestedText = StatusRequestedTextLight,
        statusAcceptedBg = StatusAcceptedBgLight,
        statusAcceptedText = StatusAcceptedTextLight,
        statusCompletedBg = StatusCompletedBgLight,
        statusCompletedText = StatusCompletedTextLight,
        statusRejectedBg = StatusRejectedBgLight,
        statusRejectedText = StatusRejectedTextLight
    )
}

private val BookBridgeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BookBridgeTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> BookBridgeLightScheme
        AppThemeMode.DARK -> BookBridgeDarkScheme
        AppThemeMode.EYE_PROTECT -> BookBridgeEyeScheme
    }

    val extraColors = when (themeMode) {
        AppThemeMode.LIGHT -> BookBridgeExtraColors(
            themeMode = AppThemeMode.LIGHT,
            backgroundDrawableRes = R.drawable.img_library_light,
            backdropScrim = LightBackground.copy(alpha = 0.86f),
            cardGlassSurface = LightSurface.copy(alpha = 0.95f),
            readerPaperBg = EyeBackground,
            readerPaperText = EyeOnBackground,
            statusAvailableBg = StatusAvailableBgLight,
            statusAvailableText = StatusAvailableTextLight,
            statusRequestedBg = StatusRequestedBgLight,
            statusRequestedText = StatusRequestedTextLight,
            statusAcceptedBg = StatusAcceptedBgLight,
            statusAcceptedText = StatusAcceptedTextLight,
            statusCompletedBg = StatusCompletedBgLight,
            statusCompletedText = StatusCompletedTextLight,
            statusRejectedBg = StatusRejectedBgLight,
            statusRejectedText = StatusRejectedTextLight
        )

        AppThemeMode.DARK -> BookBridgeExtraColors(
            themeMode = AppThemeMode.DARK,
            backgroundDrawableRes = R.drawable.img_library_dark,
            backdropScrim = DarkBackground.copy(alpha = 0.82f),
            cardGlassSurface = DarkSurface.copy(alpha = 0.92f),
            readerPaperBg = EyeBackground,
            readerPaperText = EyeOnBackground,
            statusAvailableBg = Color(0xFF143524),
            statusAvailableText = Color(0xFF86EFAC),
            statusRequestedBg = Color(0xFF3F2E10),
            statusRequestedText = Color(0xFFFCD34D),
            statusAcceptedBg = Color(0xFF1A3256),
            statusAcceptedText = Color(0xFF93C5FD),
            statusCompletedBg = Color(0xFF282452),
            statusCompletedText = Color(0xFFC4B5FD),
            statusRejectedBg = Color(0xFF431A1A),
            statusRejectedText = Color(0xFFFCA5A5)
        )

        AppThemeMode.EYE_PROTECT -> BookBridgeExtraColors(
            themeMode = AppThemeMode.EYE_PROTECT,
            backgroundDrawableRes = R.drawable.img_library_sepia,
            backdropScrim = EyeBackground.copy(alpha = 0.86f),
            cardGlassSurface = EyeSurface.copy(alpha = 0.94f),
            readerPaperBg = Color(0xFFF4EBD4),
            readerPaperText = Color(0xFF3B2D22),
            statusAvailableBg = Color(0xFFE1EAD3),
            statusAvailableText = Color(0xFF334D22),
            statusRequestedBg = Color(0xFFF1E0BD),
            statusRequestedText = Color(0xFF6B4411),
            statusAcceptedBg = Color(0xFFE3DFD3),
            statusAcceptedText = Color(0xFF3D3428),
            statusCompletedBg = Color(0xFFE7DACB),
            statusCompletedText = Color(0xFF5A371E),
            statusRejectedBg = Color(0xFFEFD2C8),
            statusRejectedText = Color(0xFF7A2A1D)
        )
    }

    CompositionLocalProvider(LocalBookBridgeColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BookBridgeTypography,
            shapes = BookBridgeShapes,
            content = content
        )
    }
}
