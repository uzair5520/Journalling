package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TradeSemanticColors(
  val profit: Color,
  val profitContainer: Color,
  val loss: Color,
  val lossContainer: Color,
)

private val LightTradeColors = TradeSemanticColors(
  profit = TradeProfitLight,
  profitContainer = TradeProfitContainerLight,
  loss = TradeLossLight,
  lossContainer = TradeLossContainerLight,
)

private val DarkTradeColors = TradeSemanticColors(
  profit = TradeProfitDark,
  profitContainer = TradeProfitContainerDark,
  loss = TradeLossDark,
  lossContainer = TradeLossContainerDark,
)

val LocalTradeColors = staticCompositionLocalOf { LightTradeColors }

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

private val JournalLightColorScheme = lightColorScheme(
  primary = SagePrimary,
  onPrimary = Color.White,
  primaryContainer = SagePrimaryContainer,
  onPrimaryContainer = SageOnPrimaryContainer,
  secondary = SlateSecondary,
  onSecondary = Color.White,
  secondaryContainer = SlateSecondaryContainer,
  onSecondaryContainer = InkPrimary,
  tertiary = TerracottaTertiary,
  onTertiary = Color.White,
  background = PaperBackground,
  onBackground = InkPrimary,
  surface = PaperBackground,
  onSurface = InkPrimary,
  surfaceVariant = PaperSurfaceVariant,
  onSurfaceVariant = InkSecondary,
  surfaceContainerLow = PaperSurface,
  surfaceContainer = PaperSurfaceElevated,
  surfaceContainerHigh = PaperSurfaceVariant,
  outline = InkOutline,
  outlineVariant = InkOutline,
)

private val JournalDarkColorScheme = darkColorScheme(
  primary = SageDarkPrimary,
  onPrimary = Color(0xFF0E261E),
  primaryContainer = SageDarkPrimaryContainer,
  onPrimaryContainer = SageDarkOnPrimaryContainer,
  secondary = SlateDarkSecondary,
  onSecondary = Color(0xFF19242E),
  secondaryContainer = SlateDarkSecondaryContainer,
  onSecondaryContainer = LinenPrimary,
  tertiary = TerracottaDarkTertiary,
  onTertiary = Color(0xFF331811),
  background = ObsidianBackground,
  onBackground = LinenPrimary,
  surface = ObsidianBackground,
  onSurface = LinenPrimary,
  surfaceVariant = ObsidianSurfaceVariant,
  onSurfaceVariant = LinenSecondary,
  surfaceContainerLow = ObsidianSurface,
  surfaceContainer = ObsidianSurfaceElevated,
  surfaceContainerHigh = ObsidianSurfaceVariant,
  outline = ObsidianOutline,
  outlineVariant = ObsidianOutline,
)

val JournalShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
)

@Composable
fun JournalTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = view.context.findActivity()?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !isDark
      controller.isAppearanceLightNavigationBars = !isDark
    }
  }

  val tradeColors = if (isDark) DarkTradeColors else LightTradeColors
  CompositionLocalProvider(LocalTradeColors provides tradeColors) {
    MaterialTheme(
      colorScheme = if (isDark) JournalDarkColorScheme else JournalLightColorScheme,
      typography = JournalTypography,
      shapes = JournalShapes,
      content = content,
    )
  }
}

private tailrec fun Context.findActivity(): Activity? {
  return when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
}
