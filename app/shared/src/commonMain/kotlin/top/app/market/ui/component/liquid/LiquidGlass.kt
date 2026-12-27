// 液态玻璃（Liquid Glass）核心效果：背景绘制、玻璃表面修饰符与玻璃卡片。
// 渲染思路沿用 Kyant0/AndroidLiquidGlass 与项目现有的 FloatingBottomBar（coui-blur drawBackdrop + AGSL lens）。

package top.app.market.ui.component.liquid

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardColors
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.CardShadow
import io.github.suqi8.coui.kmp.blur.Backdrop
import io.github.suqi8.coui.kmp.blur.BackdropEffectScope
import io.github.suqi8.coui.kmp.blur.blur
import io.github.suqi8.coui.kmp.blur.drawBackdrop
import io.github.suqi8.coui.kmp.blur.highlight.BloomStroke
import io.github.suqi8.coui.kmp.blur.highlight.Highlight
import io.github.suqi8.coui.kmp.blur.highlight.LightPosition
import io.github.suqi8.coui.kmp.blur.highlight.LightSource
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.PressFeedbackType
import top.app.market.domain.model.theme.LiquidGlassBackground
import top.app.market.ui.theme.LocalEnableLiquidGlass
import top.app.market.ui.theme.LocalLiquidGlassBackdrop
import top.app.market.ui.theme.LocalLiquidGlassStrength
import kotlin.math.max

/** 液态玻璃的强度映射：0f 接近普通磨砂，1f 折射/色散最强。 */
object LiquidGlassDefaults {
    /** 液态玻璃强度默认值（与偏好默认保持一致）。 */
    const val Strength = 0.65f

    fun blurRadiusDp(strength: Float): Dp = (1.5f + 8.5f * strength.coerceIn(0f, 1f)).dp

    fun refractionHeightDp(strength: Float): Dp = (4f + 18f * strength.coerceIn(0f, 1f)).dp

    fun refractionAmountDp(strength: Float): Dp = (4f + 18f * strength.coerceIn(0f, 1f)).dp

    fun chromaticAberration(strength: Float): Float = 0.6f * strength.coerceIn(0f, 1f)

    /** 玻璃表面覆盖色透明度：强度越高越通透，越接近纯折射。 */
    fun surfaceAlpha(strength: Float): Float {
        val s = strength.coerceIn(0f, 1f)
        return 0.76f - 0.46f * s
    }
}

/** 卡片/弹层玻璃边缘的高光描边。 */
internal val LiquidGlassEdgeHighlight = Highlight(
    width = 1.dp,
    alpha = 0.9f,
    style = BloomStroke(
        color = Color.White.copy(alpha = 0.10f),
        innerBlurRadius = 1.5.dp,
        primaryLight = LightSource(
            position = LightPosition(0.3f, -0.4f, 0f),
            color = Color.White,
            intensity = 0.9f,
        ),
        secondaryLight = LightSource(
            position = LightPosition(0.7f, 1.2f, 0f),
            color = Color.White,
            intensity = 0.35f,
        ),
        dualPeak = true,
    ),
)

/**
 * 给任意形状铺一层液态玻璃：采样 [backdrop] 并做模糊、增艳、边缘折射/色散，再叠 [surfaceColor] 与高光。
 * 运行时不支持 AGSL 或 [backdrop] 为空时退化为 [fallbackColor] 的普通半透明填充。
 */
fun Modifier.liquidGlassSurface(
    backdrop: Backdrop?,
    shape: Shape,
    strength: Float,
    surfaceColor: Color,
    fallbackColor: Color = surfaceColor,
    highlight: (BackdropEffectScope.() -> Highlight?)? = null,
): Modifier {
    val s = strength.coerceIn(0f, 1f)
    if (backdrop == null || !isRuntimeShaderSupported() || s <= 0f) {
        return this.background(color = fallbackColor, shape = shape)
    }
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            val blurPx = LiquidGlassDefaults.blurRadiusDp(s).toPx()
            padding = max(padding, 40.dp.toPx())
            vibrancy()
            blur(blurPx, blurPx)
            lens(
                refractionHeight = LiquidGlassDefaults.refractionHeightDp(s).toPx(),
                refractionAmount = LiquidGlassDefaults.refractionAmountDp(s).toPx(),
                depthEffect = false,
                chromaticAberration = LiquidGlassDefaults.chromaticAberration(s),
            )
        },
        highlight = highlight,
        onDrawSurface = { drawRect(surfaceColor) },
    )
}

/**
 * 液态玻璃卡片：签名与 COUI [Card] 对齐，液态玻璃关闭时完全走原生 Card 渲染。
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = CardDefaults.CornerRadius,
    insideMargin: PaddingValues = CardDefaults.InsideMargin,
    colors: CardColors = CardDefaults.defaultColors(),
    shadow: CardShadow? = null,
    pressFeedbackType: PressFeedbackType = PressFeedbackType.Tint,
    showIndication: Boolean = false,
    holdDownState: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glassEnabled = LocalEnableLiquidGlass.current
    val backdrop = LocalLiquidGlassBackdrop.current
    if (!glassEnabled || backdrop == null || !isRuntimeShaderSupported()) {
        Card(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = colors,
            shadow = shadow,
            pressFeedbackType = pressFeedbackType,
            showIndication = showIndication,
            holdDownState = holdDownState,
            onClick = onClick,
            onLongPress = onLongPress,
            content = content,
        )
        return
    }
    val strength = LocalLiquidGlassStrength.current
    val surface = COUITheme.colorScheme.cardBackground.copy(alpha = LiquidGlassDefaults.surfaceAlpha(strength))
    val glassModifier = modifier.liquidGlassSurface(
        backdrop = backdrop,
        shape = RoundedCornerShape(cornerRadius),
        strength = strength,
        surfaceColor = surface,
        fallbackColor = colors.color,
        highlight = { LiquidGlassEdgeHighlight },
    )
    Card(
        modifier = glassModifier,
        cornerRadius = cornerRadius,
        insideMargin = insideMargin,
        colors = colors.copy(
            color = Color.Transparent,
            pressedColor = colors.pressedColor.copy(alpha = 0.35f),
        ),
        shadow = shadow,
        pressFeedbackType = pressFeedbackType,
        showIndication = showIndication,
        holdDownState = holdDownState,
        onClick = onClick,
        onLongPress = onLongPress,
        content = content,
    )
}

/**
 * 页面级液态玻璃装饰背景。调用方需要把它铺在页面内容之下，并用 layerBackdrop 录进玻璃 backdrop。
 */
@Composable
fun LiquidGlassBackdrop(
    background: LiquidGlassBackground,
    modifier: Modifier = Modifier,
) {
    val isDark = COUITheme.colorScheme.isDark
    val palette = remember(background, isDark) { liquidGlassBackgroundPalette(background, isDark) }
    Canvas(modifier = modifier) {
        val width = size.width.coerceAtLeast(1f)
        val height = size.height.coerceAtLeast(1f)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(palette.baseStart, palette.baseMid, palette.baseEnd),
                start = Offset(0f, 0f),
                end = Offset(width, height),
            ),
        )
        val blobAlpha = if (isDark) 0.72f else 0.55f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.blobA.copy(alpha = blobAlpha), palette.blobA.copy(alpha = 0f)),
                center = Offset(width * 0.15f, height * 0.12f),
                radius = width * 0.85f,
            ),
            radius = width * 0.85f,
            center = Offset(width * 0.15f, height * 0.12f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.blobB.copy(alpha = blobAlpha), palette.blobB.copy(alpha = 0f)),
                center = Offset(width * 0.88f, height * 0.34f),
                radius = width * 0.78f,
            ),
            radius = width * 0.78f,
            center = Offset(width * 0.88f, height * 0.34f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.blobC.copy(alpha = blobAlpha * 0.9f), palette.blobC.copy(alpha = 0f)),
                center = Offset(width * 0.35f, height * 0.86f),
                radius = width * 0.9f,
            ),
            radius = width * 0.9f,
            center = Offset(width * 0.35f, height * 0.86f),
        )
    }
}

private data class LiquidGlassPalette(
    val baseStart: Color,
    val baseMid: Color,
    val baseEnd: Color,
    val blobA: Color,
    val blobB: Color,
    val blobC: Color,
)

private fun liquidGlassBackgroundPalette(
    background: LiquidGlassBackground,
    isDark: Boolean,
): LiquidGlassPalette = when (background) {
    LiquidGlassBackground.AURORA -> if (isDark) {
        LiquidGlassPalette(
            baseStart = Color(0xFF0B1020),
            baseMid = Color(0xFF141230),
            baseEnd = Color(0xFF1E1230),
            blobA = Color(0xFF2B6BFF),
            blobB = Color(0xFF8B5CF6),
            blobC = Color(0xFFEC4899),
        )
    } else {
        LiquidGlassPalette(
            baseStart = Color(0xFFEAF2FF),
            baseMid = Color(0xFFF2E9FF),
            baseEnd = Color(0xFFFFEAF6),
            blobA = Color(0xFF7FC8FF),
            blobB = Color(0xFFB79CFF),
            blobC = Color(0xFFFF9FD0),
        )
    }

    LiquidGlassBackground.OCEAN -> if (isDark) {
        LiquidGlassPalette(
            baseStart = Color(0xFF04121F),
            baseMid = Color(0xFF082033),
            baseEnd = Color(0xFF0A2B2E),
            blobA = Color(0xFF0EA5E9),
            blobB = Color(0xFF2563EB),
            blobC = Color(0xFF14B8A6),
        )
    } else {
        LiquidGlassPalette(
            baseStart = Color(0xFFEAF8FF),
            baseMid = Color(0xFFDFF3FF),
            baseEnd = Color(0xFFE6FBF4),
            blobA = Color(0xFF6FD3FF),
            blobB = Color(0xFF4FA8FF),
            blobC = Color(0xFF7FF0D0),
        )
    }

    LiquidGlassBackground.SUNSET -> if (isDark) {
        LiquidGlassPalette(
            baseStart = Color(0xFF1F1110),
            baseMid = Color(0xFF2A1416),
            baseEnd = Color(0xFF221033),
            blobA = Color(0xFFFB923C),
            blobB = Color(0xFFF43F5E),
            blobC = Color(0xFFA855F7),
        )
    } else {
        LiquidGlassPalette(
            baseStart = Color(0xFFFFF3E6),
            baseMid = Color(0xFFFFE8EA),
            baseEnd = Color(0xFFFDEBFF),
            blobA = Color(0xFFFFB37A),
            blobB = Color(0xFFFF7A9C),
            blobC = Color(0xFFC084FC),
        )
    }

    LiquidGlassBackground.MIDNIGHT -> if (isDark) {
        LiquidGlassPalette(
            baseStart = Color(0xFF06070D),
            baseMid = Color(0xFF0B0D18),
            baseEnd = Color(0xFF131022),
            blobA = Color(0xFF3B4CCA),
            blobB = Color(0xFF6D28D9),
            blobC = Color(0xFFDB2777),
        )
    } else {
        LiquidGlassPalette(
            baseStart = Color(0xFFEEF0F8),
            baseMid = Color(0xFFE4E7F4),
            baseEnd = Color(0xFFEFEAF8),
            blobA = Color(0xFFA5B4FC),
            blobB = Color(0xFF818CF8),
            blobC = Color(0xFFF0ABFC),
        )
    }
}