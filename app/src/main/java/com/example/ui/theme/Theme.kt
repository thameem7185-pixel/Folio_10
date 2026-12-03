package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TutorExtendedColors(
    val isDark: Boolean,
    val elevatedSurface: Color,
    val hairlineBorder: Color,
    val statusSuccess: Color,
    val statusError: Color,
    val amberAccent: Color,
    val amberSoftBg: Color,
    val amberBorder: Color,
    val focusGlow: Color,
)

private val LightExtendedColors = TutorExtendedColors(
    isDark = false,
    elevatedSurface = Color(0xFFF6F3EC),
    hairlineBorder = LightHairlineBorder,
    statusSuccess = StatusSuccessLight,
    statusError = StatusErrorLight,
    amberAccent = SaffronSecondary,
    amberSoftBg = AmberSoftLight,
    amberBorder = AmberBorderLight,
    focusGlow = IndigoPrimary,
)

private val DarkExtendedColors = TutorExtendedColors(
    isDark = true,
    elevatedSurface = SlateSurfaceVariant,
    hairlineBorder = DarkHairlineBorder,
    statusSuccess = StatusSuccessDark,
    statusError = StatusErrorDark,
    amberAccent = AmberBright,
    amberSoftBg = AmberSoftDark,
    amberBorder = AmberBorderDark,
    focusGlow = IndigoDarkPrimary,
)

val LocalTutorColors = staticCompositionLocalOf { LightExtendedColors }

object TutorTheme {
    val colors: TutorExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalTutorColors.current
}

private val LightColors = lightColorScheme(
    primary = IndigoPrimary,
    onPrimary = IndigoOnPrimary,
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoOnContainer,
    secondary = SaffronSecondary,
    onSecondary = SaffronOnSecondary,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = EmeraldTertiary,
    onTertiary = EmeraldOnTertiary,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldOnContainer,
    background = IvoryBackground,
    onBackground = InkOnBackground,
    surface = CardSurface,
    onSurface = InkOnBackground,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = SlateOnSurfaceVariant,
    outline = SubtleOutline,
    error = ErrorRed,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColors = darkColorScheme(
    primary = IndigoDarkPrimary,
    onPrimary = IndigoDarkOnPrimary,
    primaryContainer = IndigoDarkContainer,
    onPrimaryContainer = IndigoDarkOnContainer,
    secondary = SaffronDarkSecondary,
    onSecondary = SaffronDarkOnSecondary,
    secondaryContainer = SaffronDarkContainer,
    onSecondaryContainer = SaffronDarkOnContainer,
    tertiary = EmeraldDarkTertiary,
    onTertiary = EmeraldDarkOnTertiary,
    tertiaryContainer = EmeraldDarkContainer,
    onTertiaryContainer = EmeraldDarkOnContainer,
    background = MidnightBackground,
    onBackground = LightInk,
    surface = SlateSurface,
    onSurface = LightInk,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = MutedSlateText,
    outline = DarkOutline,
    error = ErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
private fun animateThemeColor(target: Color, label: String): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 200),
        label = label,
    )
    return animated
}

@Composable
private fun animatedColorScheme(target: ColorScheme): ColorScheme = target.copy(
    primary = animateThemeColor(target.primary, "primary"),
    onPrimary = animateThemeColor(target.onPrimary, "onPrimary"),
    primaryContainer = animateThemeColor(target.primaryContainer, "primaryContainer"),
    onPrimaryContainer = animateThemeColor(target.onPrimaryContainer, "onPrimaryContainer"),
    secondary = animateThemeColor(target.secondary, "secondary"),
    onSecondary = animateThemeColor(target.onSecondary, "onSecondary"),
    secondaryContainer = animateThemeColor(target.secondaryContainer, "secondaryContainer"),
    onSecondaryContainer = animateThemeColor(target.onSecondaryContainer, "onSecondaryContainer"),
    tertiary = animateThemeColor(target.tertiary, "tertiary"),
    onTertiary = animateThemeColor(target.onTertiary, "onTertiary"),
    tertiaryContainer = animateThemeColor(target.tertiaryContainer, "tertiaryContainer"),
    onTertiaryContainer = animateThemeColor(target.onTertiaryContainer, "onTertiaryContainer"),
    background = animateThemeColor(target.background, "background"),
    onBackground = animateThemeColor(target.onBackground, "onBackground"),
    surface = animateThemeColor(target.surface, "surface"),
    onSurface = animateThemeColor(target.onSurface, "onSurface"),
    surfaceVariant = animateThemeColor(target.surfaceVariant, "surfaceVariant"),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant, "onSurfaceVariant"),
    outline = animateThemeColor(target.outline, "outline"),
    error = animateThemeColor(target.error, "error"),
    errorContainer = animateThemeColor(target.errorContainer, "errorContainer"),
    onErrorContainer = animateThemeColor(target.onErrorContainer, "onErrorContainer"),
)

@Composable
fun CbseTutorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val targetScheme = if (darkTheme) DarkColors else LightColors
    val targetExtended = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = animatedColorScheme(targetScheme)
    val extendedColors = targetExtended.copy(
        elevatedSurface = animateThemeColor(targetExtended.elevatedSurface, "elevatedSurface"),
        hairlineBorder = animateThemeColor(targetExtended.hairlineBorder, "hairlineBorder"),
        statusSuccess = animateThemeColor(targetExtended.statusSuccess, "statusSuccess"),
        statusError = animateThemeColor(targetExtended.statusError, "statusError"),
        amberAccent = animateThemeColor(targetExtended.amberAccent, "amberAccent"),
        amberSoftBg = animateThemeColor(targetExtended.amberSoftBg, "amberSoftBg"),
        amberBorder = animateThemeColor(targetExtended.amberBorder, "amberBorder"),
        focusGlow = animateThemeColor(targetExtended.focusGlow, "focusGlow"),
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    CompositionLocalProvider(LocalTutorColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}

