package top.app.market.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import io.github.suqi8.coui.kmp.blur.LayerBackdrop

val LocalEnableBlur = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { false }
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { false }
val LocalEnableNavigationBadge = staticCompositionLocalOf { true }
val LocalEnableLiquidGlass = staticCompositionLocalOf { false }
val LocalLiquidGlassStrength = staticCompositionLocalOf { 0.65f }
val LocalLiquidGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }
