package top.app.market.ui.component.blur

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import top.app.market.ui.component.liquid.LiquidGlassDefaults
import top.app.market.ui.component.liquid.LiquidGlassEdgeHighlight
import top.app.market.ui.component.liquid.liquidGlassSurface
import top.app.market.ui.theme.LocalEnableBlur
import top.app.market.ui.theme.LocalEnableLiquidGlass
import top.app.market.ui.theme.LocalLiquidGlassStrength
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.blur.BlendColorEntry
import io.github.suqi8.coui.kmp.blur.BlurColors
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.ProgressiveBlur
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.progressiveTextureBlur
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.blur.textureBlur
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.MaterialBlurBlendMode
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurSpec
import io.github.suqi8.coui.kmp.theme.COUITheme

/** 當前頁面的背景錄製層，由各頁面 Scaffold 提供給同頁 OverlayDialog / OverlayBottomSheet 使用。 */
val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Immutable
class PanelBlur(val backgroundModifier: Modifier, val backgroundColor: Color)

@Composable
fun Modifier.defaultBlurEffect(
    backdrop: LayerBackdrop,
): Modifier = this.textureBlur(
    backdrop = backdrop,
    shape = RectangleShape,
    blurRadius = 25f,
    colors = BlurColors(
        blendColors = listOf(
            BlendColorEntry(color = COUITheme.colorScheme.backgroundWithCard.copy(0.8f)),
        ),
    ),
)

@Composable
fun Modifier.progressiveBarBlur(
    backdrop: LayerBackdrop,
): Modifier = this.progressiveTextureBlur(
    backdrop = backdrop,
    shape = RectangleShape,
    blurRadius = 10f,
    gradient = ProgressiveBlur.Top.copy(curve = 2.2f),
    colors = BlurColors(
        blendColors = listOf(
            BlendColorEntry(color = COUITheme.colorScheme.backgroundWithCard.copy(0.3f)),
        ),
    ),
)

@Composable
fun Modifier.progressiveBottomBarBlur(
    backdrop: LayerBackdrop,
): Modifier = this.progressiveTextureBlur(
    backdrop = backdrop,
    shape = RectangleShape,
    blurRadius = 10f,
    gradient = ProgressiveBlur.Bottom.copy(curve = 2.2f),
    colors = BlurColors(
        blendColors = listOf(
            BlendColorEntry(color = COUITheme.colorScheme.backgroundWithCard.copy(0.3f)),
        ),
    ),
)

@Composable
fun rememberBlurEnabled(): State<Boolean> {
    val enabled = LocalEnableBlur.current || LocalEnableLiquidGlass.current
    return remember(enabled) { mutableStateOf(enabled && isRuntimeShaderSupported()) }
}

@Composable
fun rememberBlurBackdrop(): LayerBackdrop? {
    if (!rememberBlurEnabled().value || !isRuntimeShaderSupported()) return null
    val surfaceColor = COUITheme.colorScheme.backgroundWithCard
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

@Composable
fun rememberMaterialBackdropProvider(backdrop: Backdrop?): MaterialBackdropProvider? {
    val active = LocalEnableBlur.current && isRuntimeShaderSupported()
    return remember(backdrop, active) {
        if (active && backdrop != null) {
            MaterialBackdropProvider { spec, shape ->
                Modifier.couiViewBlur(backdrop = backdrop, style = spec.toViewBlurStyle(), shape = shape)
            }
        } else {
            null
        }
    }
}

@Composable
fun rememberPopupMaterialBlur(backdrop: Backdrop?): MaterialBlurProvider? {
    val liquidGlass = LocalEnableLiquidGlass.current
    val strength = LocalLiquidGlassStrength.current
    val active = (LocalEnableBlur.current || liquidGlass) && isRuntimeShaderSupported()
    val surface = COUITheme.colorScheme.cardBackground
    return remember(backdrop, active, liquidGlass, strength, surface) {
        if (!active || backdrop == null) {
            null
        } else if (liquidGlass) {
            MaterialBlurProvider { _, shape ->
                Modifier.liquidGlassSurface(
                    backdrop = backdrop,
                    shape = shape,
                    strength = strength,
                    surfaceColor = surface.copy(alpha = LiquidGlassDefaults.surfaceAlpha(strength)),
                    fallbackColor = surface,
                    highlight = { LiquidGlassEdgeHighlight },
                )
            }
        } else {
            MaterialBlurProvider { spec, shape ->
                Modifier.couiMaterialBlur(backdrop = backdrop, style = spec.toMaterialBlurStyle(), shape = shape)
            }
        }
    }
}

@Composable
fun panelBlur(style: (isDark: Boolean) -> MaterialBlurStyle): PanelBlur? {
    val backdrop = LocalPageBackdrop.current
    val liquidGlass = LocalEnableLiquidGlass.current
    if ((!LocalEnableBlur.current && !liquidGlass) || backdrop == null || !isRuntimeShaderSupported()) return null
    if (liquidGlass) {
        val strength = LocalLiquidGlassStrength.current
        val surface = COUITheme.colorScheme.cardBackground
        return PanelBlur(
            backgroundModifier = Modifier.liquidGlassSurface(
                backdrop = backdrop,
                shape = RoundedCornerShape(45.dp),
                strength = strength,
                surfaceColor = surface.copy(alpha = LiquidGlassDefaults.surfaceAlpha(strength)),
                fallbackColor = surface,
                highlight = { LiquidGlassEdgeHighlight },
            ),
            backgroundColor = Color.Transparent,
        )
    }
    return PanelBlur(
        backgroundModifier = Modifier.couiMaterialBlur(
            backdrop = backdrop,
            style = style(COUITheme.colorScheme.isDark),
        ),
        backgroundColor = Color.Transparent,
    )
}

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurActive: Boolean = rememberBlurEnabled().value,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = if (blurActive && backdrop != null) {
            Modifier.defaultBlurEffect(backdrop)
        } else {
            Modifier
        },
    ) {
        content()
    }
}

private fun MaterialBackdropSpec.toViewBlurStyle(): ViewBlurStyle = ViewBlurStyle(
    blurRadiusPx = blurRadiusPx,
    layer1 = layer1,
    mode1 = mode1,
    layer2 = layer2,
    mode2 = mode2,
)

private fun MaterialBlurSpec.toMaterialBlurStyle(): MaterialBlurStyle = MaterialBlurStyle(
    blurRadiusPx = blurRadiusPx,
    mixColor = mixColor,
    blendColor = blendColor,
    blendMode = when (blendMode) {
        MaterialBlurBlendMode.Overlay -> MaterialBlendMode.Overlay
        MaterialBlurBlendMode.ColorDodge -> MaterialBlendMode.ColorDodge
        MaterialBlurBlendMode.GlowOverlay -> MaterialBlendMode.GlowOverlay
        MaterialBlurBlendMode.GlowColorDodge -> MaterialBlendMode.GlowColorDodge
    },
)
