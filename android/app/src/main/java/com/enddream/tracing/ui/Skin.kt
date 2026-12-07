package com.enddream.tracing.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.TextStyles

enum class UiStyle(val key: String) {
    MATERIAL("material"),
    MIUIX("miuix");

    companion object {
        fun of(key: String): UiStyle = entries.firstOrNull { it.key == key } ?: MATERIAL
    }
}

val LocalUiStyle = compositionLocalOf { UiStyle.MATERIAL }

val isMiuix: Boolean
    @Composable get() = LocalUiStyle.current == UiStyle.MIUIX

@Composable
fun miuixColors(dark: Boolean): Colors =
    if (dark) top.yukonga.miuix.kmp.theme.darkColorScheme()
    else top.yukonga.miuix.kmp.theme.lightColorScheme()

private val MiuixDarkBackground = Color(0xFF000000)
private val MiuixDarkSurface = Color(0xFF242424)
private val MiuixDarkSurfaceVariant = Color(0xFF2A2A2A)

fun miuixMaterialScheme(colors: Colors, dark: Boolean): ColorScheme {
    val primary = colors.primary
    val onPrimary = colors.onPrimary
    val primaryContainer = colors.primaryContainer
    val onPrimaryContainer = colors.onPrimaryContainer
    val secondary = colors.secondary
    val onSecondary = colors.onSecondary
    val secondaryContainer = colors.secondaryContainer
    val onSecondaryContainer = colors.onSecondaryContainer
    val tertiary = colors.tertiaryContainer
    val onTertiary = colors.onTertiaryContainer
    val error = colors.error
    val onError = colors.onError
    val errorContainer = colors.errorContainer
    val onErrorContainer = colors.onErrorContainer
    val background = if (dark) MiuixDarkBackground else colors.background
    val onBackground = colors.onBackground
    val surface = if (dark) MiuixDarkSurface else colors.surface
    val onSurface = colors.onSurface
    val surfaceVariant = if (dark) MiuixDarkSurfaceVariant else colors.surfaceContainerHighest
    val onSurfaceVariant = colors.onSurfaceSecondary
    val outline = colors.outline
    val outlineVariant = colors.dividerLine
    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            outline = outline,
            outlineVariant = outlineVariant
        )
    }
}

private fun TextStyle.at(size: TextUnit, weight: FontWeight? = null): TextStyle =
    copy(
        fontSize = size,
        lineHeight = size * 1.35f,
        fontWeight = weight ?: fontWeight,
        letterSpacing = 0.1.em
    )

fun miuixTypography(styles: TextStyles): Typography = Typography(
    displayLarge = styles.headline1.at(24.sp),
    displayMedium = styles.headline1.at(22.sp),
    displaySmall = styles.headline1.at(20.sp),
    headlineLarge = styles.headline1.at(20.sp),
    headlineMedium = styles.headline1.at(18.sp),
    headlineSmall = styles.headline2.at(16.sp),
    titleLarge = styles.title1.at(18.sp),
    titleMedium = styles.title2.at(16.sp),
    titleSmall = styles.title3.at(14.sp),
    bodyLarge = styles.body1.at(14.sp),
    bodyMedium = styles.body1.at(13.sp),
    bodySmall = styles.footnote1.at(12.sp),
    labelLarge = styles.button.at(13.sp),
    labelMedium = styles.footnote1.at(12.sp),
    labelSmall = styles.footnote2.at(11.sp)
)

@Composable
fun chipContentColor(selected: Boolean): Color {
    if (!selected) return TextPrimary
    return if (isMiuix) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.primary
}
