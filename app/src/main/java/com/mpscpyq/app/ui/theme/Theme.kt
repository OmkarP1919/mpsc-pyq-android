package com.mpscpyq.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.mpscpyq.app.data.model.ThemeMode

@Immutable
data class SemanticColors(
    val correct: Color,
    val correctBg: Color,
    val incorrect: Color,
    val incorrectBg: Color,
    val review: Color,
    val reviewBg: Color,
    val answeredMarked: Color,
    val answeredMarkedBg: Color,
    val accentSoft: Color,
    val cardBorder: Color,
    val textTertiary: Color,
    val isDark: Boolean
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        correct = StatusCorrect,
        correctBg = StatusCorrectBg,
        incorrect = StatusIncorrect,
        incorrectBg = StatusIncorrectBg,
        review = StatusReview,
        reviewBg = StatusReviewBg,
        answeredMarked = StatusAnsweredMarked,
        answeredMarkedBg = StatusAnsweredMarkedBg,
        accentSoft = AccentIndigoSoft,
        cardBorder = LightOutline,
        textTertiary = LightTextTertiary,
        isDark = false
    )
}

private val LightColors = lightColorScheme(
    primary = AccentIndigo,
    onPrimary = Color.White,
    primaryContainer = AccentIndigoSoft,
    onPrimaryContainer = AccentIndigo,
    secondary = LightTextSecondary,
    onSecondary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = StatusIncorrect,
    onError = Color.White,
    errorContainer = StatusIncorrectBg,
    onErrorContainer = StatusIncorrect
)

private val DarkColors = darkColorScheme(
    primary = AccentIndigoDark,
    onPrimary = Color(0xFF0A1B45),
    primaryContainer = AccentIndigoSoftDark,
    onPrimaryContainer = AccentIndigoDark,
    secondary = DarkTextSecondary,
    onSecondary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = StatusIncorrectDark,
    onError = Color(0xFF3A0C12),
    errorContainer = StatusIncorrectBgDark,
    onErrorContainer = StatusIncorrectDark
)

@Composable
fun MpscPyqTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) DarkColors else LightColors
    val semantic = if (useDark) {
        SemanticColors(
            correct = StatusCorrectDark,
            correctBg = StatusCorrectBgDark,
            incorrect = StatusIncorrectDark,
            incorrectBg = StatusIncorrectBgDark,
            review = StatusReviewDark,
            reviewBg = StatusReviewBgDark,
            answeredMarked = Color(0xFFB59CF7),
            answeredMarkedBg = Color(0xFF281F40),
            accentSoft = AccentIndigoSoftDark,
            cardBorder = DarkOutline,
            textTertiary = DarkTextTertiary,
            isDark = true
        )
    } else {
        SemanticColors(
            correct = StatusCorrect,
            correctBg = StatusCorrectBg,
            incorrect = StatusIncorrect,
            incorrectBg = StatusIncorrectBg,
            review = StatusReview,
            reviewBg = StatusReviewBg,
            answeredMarked = StatusAnsweredMarked,
            answeredMarkedBg = StatusAnsweredMarkedBg,
            accentSoft = AccentIndigoSoft,
            cardBorder = LightOutline,
            textTertiary = LightTextTertiary,
            isDark = false
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MpscTypography,
            content = content
        )
    }
}

object MpscTheme {
    val semantic: SemanticColors
        @Composable get() = LocalSemanticColors.current
}
