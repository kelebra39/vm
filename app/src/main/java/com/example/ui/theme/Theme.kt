package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DiagSemanticColors(
  val ok: Color,
  val okContainer: Color,
  val warning: Color,
  val warningContainer: Color,
  val fault: Color,
  val faultContainer: Color,
  val gaugeTrack: Color,
  val gaugeAmber: Color,
  val gaugeCyan: Color,
)

private val DarkDiagColors =
  DiagSemanticColors(
    ok = StatusOkGreen,
    okContainer = StatusOkGreenDarkBg,
    warning = StatusWarnYellow,
    warningContainer = StatusWarnDarkBg,
    fault = StatusFaultRed,
    faultContainer = StatusFaultDarkBg,
    gaugeTrack = SlateSurfaceHighest,
    gaugeAmber = DieselAmber,
    gaugeCyan = DiagCyan,
  )

private val LightDiagColors =
  DiagSemanticColors(
    ok = Color(0xFF15803D),
    okContainer = StatusOkGreenLightBg,
    warning = Color(0xFFB45309),
    warningContainer = StatusWarnLightBg,
    fault = Color(0xFFDC2626),
    faultContainer = StatusFaultLightBg,
    gaugeTrack = WorkshopSurfaceHigh,
    gaugeAmber = WorkshopAmber,
    gaugeCyan = WorkshopCyan,
  )

val LocalDiagColors = staticCompositionLocalOf { DarkDiagColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = DieselAmber,
    onPrimary = Color(0xFF1B1100),
    primaryContainer = DieselAmberSoft,
    onPrimaryContainer = DieselAmberLight,
    secondary = DiagCyan,
    onSecondary = Color(0xFF001F2E),
    secondaryContainer = DiagCyanSoft,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = StatusOkGreen,
    onTertiary = Color(0xFF00210D),
    background = CarbonBg,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLowest = CarbonBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = SlateSurfaceHigh,
    surfaceContainerHigh = SlateSurfaceHighest,
    outline = SlateOutline,
    outlineVariant = SlateOutlineVariant,
    error = StatusFaultRed,
    onError = Color.White,
    errorContainer = StatusFaultDarkBg,
    onErrorContainer = Color(0xFFFCA5A5),
  )

private val LightColorScheme =
  lightColorScheme(
    primary = WorkshopAmber,
    onPrimary = Color.White,
    primaryContainer = WorkshopAmberSoft,
    onPrimaryContainer = Color(0xFF431407),
    secondary = WorkshopCyan,
    onSecondary = Color.White,
    secondaryContainer = WorkshopCyanSoft,
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF15803D),
    onTertiary = Color.White,
    background = WorkshopBg,
    onBackground = TextPrimaryLight,
    surface = WorkshopSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = WorkshopSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainerLowest = WorkshopSurface,
    surfaceContainerLow = WorkshopBg,
    surfaceContainer = WorkshopSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = WorkshopOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = StatusFaultLightBg,
    onErrorContainer = Color(0xFF7F1D1D),
  )

@Composable
fun VmDiagnostTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val diagColors = if (darkTheme) DarkDiagColors else LightDiagColors

  CompositionLocalProvider(LocalDiagColors provides diagColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = Typography,
      content = content,
    )
  }
}
