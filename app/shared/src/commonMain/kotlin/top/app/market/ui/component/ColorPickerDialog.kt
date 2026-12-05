package top.app.market.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.jetbrains.compose.resources.stringResource
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.confirm
import top.app.market.resources.theme_accent_default
import top.app.market.ui.component.blur.panelBlur
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.ColorSwatchPicker
import io.github.suqi8.coui.kmp.basic.HsvHueSlider
import io.github.suqi8.coui.kmp.basic.HsvSaturationSlider
import io.github.suqi8.coui.kmp.basic.HsvValueSlider
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogButtonBarDefaults
import io.github.suqi8.coui.kmp.layout.DialogDefaults
import io.github.suqi8.coui.kmp.overlay.OverlayDialog
import io.github.suqi8.coui.kmp.squircle.squircleBackground
import io.github.suqi8.coui.kmp.squircle.squircleBorder
import io.github.suqi8.coui.kmp.theme.COUITheme

private val PRESET_COLOR_HEX = listOf(
    0xFF5B7CFF, 0xFF32ADE6, 0xFF00C8BE, 0xFF34C759, 0xFF7ED321, 0xFFF7B500,
    0xFFFF9500, 0xFFF65E5E, 0xFFFF2D55, 0xFFAF52C2, 0xFF5856D6, 0xFF8E8E93,
)

@Composable
fun ColorPickerDialog(
    show: Boolean,
    initialColor: Color,
    title: String,
    onDismissRequest: () -> Unit,
    onConfirm: (Color) -> Unit,
    modifier: Modifier = Modifier,
    onResetRequest: (() -> Unit)? = null,
) {
    val initialHsv = remember(show) { colorToHsv(initialColor) }
    var hue by remember(show) { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember(show) { mutableFloatStateOf(initialHsv[1]) }
    var value by remember(show) { mutableFloatStateOf(initialHsv[2]) }
    val currentColor = hsvToColor(hue, saturation, value)
    val presetRows = remember { PRESET_COLOR_HEX.map(::Color).chunked(6) }
    val blur = panelBlur(MaterialBlurDefaults::dialog)

    OverlayDialog(
        show = show,
        title = title,
        backgroundModifier = blur?.backgroundModifier ?: Modifier,
        backgroundColor = blur?.backgroundColor ?: DialogDefaults.backgroundColor(),
        materialStroke = blur != null,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        customContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .squircleBorder(1.dp, COUITheme.colorScheme.outline, CardDefaults.CornerRadius)
                            .squircleBackground(color = currentColor, cornerRadius = CardDefaults.CornerRadius),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "#%06X".format(currentColor.toArgb() and 0xFFFFFF),
                        style = COUITheme.textStyles.headlineXS,
                        color = COUITheme.colorScheme.labelPrimary,
                    )
                }
                HsvHueSlider(
                    currentHue = hue,
                    onHueChanged = { newHue -> hue = newHue * 360f },
                )
                HsvSaturationSlider(
                    currentHue = hue,
                    currentSaturation = saturation,
                    onSaturationChanged = { saturation = it },
                )
                HsvValueSlider(
                    currentHue = hue,
                    currentSaturation = saturation,
                    currentValue = value,
                    onValueChanged = { value = it },
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    presetRows.forEach { rowColors ->
                        val selectedIndex = rowColors.indexOfFirst { it.toArgb() == currentColor.toArgb() }
                        ColorSwatchPicker(
                            colors = rowColors,
                            selectedIndex = selectedIndex,
                            onSwatchSelected = { index ->
                                val picked = rowColors.getOrNull(index) ?: return@ColorSwatchPicker
                                val pickedHsv = colorToHsv(picked)
                                hue = pickedHsv[0]
                                saturation = pickedHsv[1]
                                value = pickedHsv[2]
                            },
                            swatchSize = 30.dp,
                            cellSize = 40.dp,
                        )
                    }
                }
            }
        },
    ) {
        DialogButtonBar(
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.cancel),
                onClick = onDismissRequest,
            ),
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.confirm),
                recommended = true,
                onClick = { onConfirm(currentColor) },
            ),
            neutral = onResetRequest?.let { reset ->
                DialogButtonBarAction(
                    text = stringResource(Res.string.theme_accent_default),
                    onClick = reset,
                )
            },
            neutralColors = if (blur != null) {
                DialogButtonBarDefaults.materialButtonColors()
            } else {
                DialogButtonBarDefaults.buttonColors()
            },
        )
    }
}

private fun colorToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val hue = when {
        delta <= 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    val saturation = if (max <= 0f) 0f else delta / max
    return floatArrayOf(hue, saturation, max)
}

private fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val chroma = value * saturation
    val x = chroma * (1f - abs((hue / 60f) % 2f - 1f))
    val m = value - chroma
    val (r, g, b) = when {
        hue < 60f -> Triple(chroma, x, 0f)
        hue < 120f -> Triple(x, chroma, 0f)
        hue < 180f -> Triple(0f, chroma, x)
        hue < 240f -> Triple(0f, x, chroma)
        hue < 300f -> Triple(x, 0f, chroma)
        else -> Triple(chroma, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}
