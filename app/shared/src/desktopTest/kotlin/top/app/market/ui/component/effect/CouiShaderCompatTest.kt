package top.app.market.ui.component.effect

import androidx.compose.ui.graphics.Color
import io.github.suqi8.coui.kmp.shader.RuntimeShader
import io.github.suqi8.coui.kmp.shader.asBrush
import io.github.suqi8.coui.kmp.shader.asComposeShader
import io.github.suqi8.coui.kmp.shader.isRenderEffectSupported
import io.github.suqi8.coui.kmp.shader.isRuntimeShaderSupported
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class CouiShaderCompatTest {

    @Test
    fun skikoRuntimeShaderProducesComposeShaderAndBrushWithoutAbiMismatch() {
        assertTrue(isRuntimeShaderSupported())
        assertTrue(isRenderEffectSupported())

        val shader = RuntimeShader(
            """
            uniform vec4 uColor;
            uniform float uScale;
            half4 main(vec2 fragCoord) {
                return half4(uColor.rgb * uScale, uColor.a);
            }
            """.trimIndent(),
        )
        shader.setColorUniform("uColor", Color.Cyan)
        shader.setFloatUniform("uScale", 0.5f)

        assertNotNull(shader.asComposeShader())
        assertNotNull(shader.asBrush())
    }

    @Test
    fun bgEffectPainterBuildsBrushOnDesktopSkiko() {
        val painter = BgEffectPainter()
        val preset = BgEffectConfig.get(DeviceType.PAD, isDark = true)

        painter.updatePresetIfNeeded(DeviceType.PAD, isDark = true)
        painter.updateResolution(1280f, 800f)
        painter.updateBoundIfNeeded(logoHeight = 200f, totalHeight = 800f, totalWidth = 1280f)
        painter.updateAnimTime(1f)
        painter.updatePointsAnim(1f, preset)
        painter.updateColors(preset, stage = 0.5f)

        assertNotNull(painter.brush)
    }
}
