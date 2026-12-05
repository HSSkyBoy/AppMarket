package top.app.market.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.app.market.domain.model.download.DownloadPhase
import top.app.market.domain.model.download.DownloadState
import top.app.market.resources.Res
import top.app.market.resources.download_paused
import top.app.market.resources.downloading_short
import top.app.market.resources.install
import top.app.market.resources.installing_short
import top.app.market.resources.waiting_install_confirmation
import top.app.market.ui.model.AppActionKind
import org.jetbrains.compose.resources.stringResource
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonColors
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.InstallLoadProgress
import io.github.suqi8.coui.kmp.basic.InstallLoadProgressDefaults
import io.github.suqi8.coui.kmp.basic.InstallLoadState
import io.github.suqi8.coui.kmp.basic.InstallLoadStyle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButtonColors
import io.github.suqi8.coui.kmp.theme.COUITheme

private val AppButtonMinFontSize = 8.sp

@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
) {
    AppButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        insideMargin = insideMargin,
    ) {
        AppButtonText(text)
    }
}

@Composable
fun AppButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = colors,
        insideMargin = insideMargin,
        content = content,
    )
}

@Composable
fun AppTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Dp = ButtonDefaults.CornerRadius,
    minWidth: Dp = ButtonDefaults.MinWidth,
    minHeight: Dp = ButtonDefaults.MinHeight,
    colors: TextButtonColors = ButtonDefaults.textButtonColors(),
    insideMargin: PaddingValues = ButtonDefaults.InsideMargin,
) {
    val mappedColors = remember(colors) {
        ButtonColors(
            color = colors.color,
            disabledColor = colors.disabledColor,
            contentColor = colors.textColor,
            disabledContentColor = colors.disabledTextColor,
        )
    }
    AppButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        cornerRadius = cornerRadius,
        minWidth = minWidth,
        minHeight = minHeight,
        colors = mappedColors,
        insideMargin = insideMargin,
    ) {
        AppButtonText(text)
    }
}

/** 搭配自訂 [AppButton] 內容使用的彈性縮字標籤，窄按鈕內自動縮小字級以避免截斷。 */
@Composable
fun AppButtonText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val style = ButtonDefaults.textStyleSmall()
    val maxFontSize = style.fontSize.takeUnless { it == TextUnit.Unspecified } ?: 14.sp
    val minFontSize = if (maxFontSize.value < AppButtonMinFontSize.value) maxFontSize else AppButtonMinFontSize
    Text(
        text = text,
        modifier = modifier,
        color = color ?: Color.Unspecified,
        autoSize = DescendingSpAutoSize(minFontSize = minFontSize, maxFontSize = maxFontSize),
        style = style,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

private data class DescendingSpAutoSize(
    val minFontSize: TextUnit,
    val maxFontSize: TextUnit,
) : TextAutoSize {
    override fun TextAutoSizeLayoutScope.getFontSize(
        constraints: Constraints,
        text: AnnotatedString,
    ): TextUnit {
        var currentSp = maxFontSize.value
        while (currentSp > minFontSize.value) {
            val result = performLayout(constraints, text, currentSp.sp)
            val overflowed = result.hasVisualOverflow ||
                    (result.lineCount > 0 && result.isLineEllipsized(0))
            if (!overflowed) return currentSp.sp
            currentSp -= 0.5f
        }
        return minFontSize
    }
}

private val ActionButtonMinHeight = 32.dp
private val ActionButtonInsideMargin = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
private val ActiveDownloadPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
    DownloadPhase.PAUSED,
    DownloadPhase.INSTALLING,
    DownloadPhase.AWAITING_USER_ACTION,
)
private val CancelableDownloadPhases = setOf(
    DownloadPhase.QUEUED,
    DownloadPhase.DOWNLOADING,
    DownloadPhase.AWAITING_USER_ACTION,
)

@Composable
fun AppCompactButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = appTintedButtonColors(),
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
) {
    AppButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        colors = colors,
        cornerRadius = ButtonDefaults.CornerRadius,
        minHeight = minHeight,
        insideMargin = insideMargin,
        modifier = modifier,
    )
}

@Composable
private fun tintedContainerColor(): Color =
    COUITheme.colorScheme.primary.copy(alpha = if (COUITheme.colorScheme.isDark) 0.2f else 0.08f)

@Composable
private fun appTintedButtonColors(): ButtonColors = ButtonDefaults.buttonColors(
    color = tintedContainerColor(),
    contentColor = contrastColor(
        foreground = COUITheme.colorScheme.primary,
        background = tintedContainerColor().compositeOver(COUITheme.colorScheme.backgroundWithCard),
    ),
)

@Composable
fun AppActionButton(
    packageName: String,
    actionText: String,
    actionKind: AppActionKind,
    downloadState: DownloadState?,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    minHeight: Dp = ActionButtonMinHeight,
    insideMargin: PaddingValues = ActionButtonInsideMargin,
    onAction: () -> Unit,
    onResumeDownload: () -> Unit,
    onInstallDownloaded: (String) -> Unit,
    onCancel: (String) -> Unit,
) {
    // 無帳號體系可執行預約，按鈕僅作狀態展示。
    if (actionKind == AppActionKind.RESERVE) {
        AppCompactButton(
            text = actionText,
            onClick = {},
            enabled = false,
            modifier = modifier,
            minHeight = minHeight,
            insideMargin = insideMargin,
        )
        return
    }

    val activePhase = downloadState?.phase in ActiveDownloadPhases
    if (downloadState != null && activePhase) {
        val percent = downloadState.progress
        val label = when (downloadState.phase) {
            DownloadPhase.PAUSED -> stringResource(Res.string.download_paused)
            DownloadPhase.INSTALLING -> stringResource(Res.string.installing_short)
            DownloadPhase.AWAITING_USER_ACTION -> stringResource(Res.string.waiting_install_confirmation)
            else -> percent?.let { "$it%" } ?: stringResource(Res.string.downloading_short)
        }
        val fraction = if (
            downloadState.phase == DownloadPhase.INSTALLING ||
            downloadState.phase == DownloadPhase.AWAITING_USER_ACTION
        ) {
            1f
        } else {
            (percent ?: 0).coerceIn(0, 100) / 100f
        }
        val loadState = if (downloadState.isPaused) InstallLoadState.Paused else InstallLoadState.Loading
        val primary = COUITheme.colorScheme.primary
        val trackColor = tintedContainerColor()
        val labelStyle = ButtonDefaults.textStyleSmall()
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        val minCapsuleWidth = remember(label, labelStyle, density) {
            with(density) {
                (textMeasurer.measure(label, style = labelStyle).size.width.toDp() + 24.dp)
                    .coerceIn(68.dp, 128.dp)
            }
        }
        InstallLoadProgress(
            text = label,
            onClick = {
                if (downloadState.isPaused) {
                    onResumeDownload()
                } else if (downloadState.phase in CancelableDownloadPhases) {
                    onCancel(packageName)
                }
            },
            modifier = modifier
                .widthIn(min = minCapsuleWidth)
                .heightIn(min = minHeight),
            state = loadState,
            progress = fraction,
            enabled = enabled,
            style = InstallLoadStyle.Small,
            colors = InstallLoadProgressDefaults.installLoadProgressColors(
                progressColor = primary,
                trackColor = trackColor,
                contentColor = contrastColor(
                    foreground = primary,
                    background = trackColor.compositeOver(COUITheme.colorScheme.backgroundWithCard),
                ),
                onProgressContentColor = contrastColor(
                    foreground = COUITheme.colorScheme.onPrimary,
                    background = primary,
                ),
            ),
            textStyle = labelStyle,
        )
        return
    }

    val buttonText = when {
        downloadState?.isComplete == true -> stringResource(Res.string.install)
        else -> actionText
    }
    val click: () -> Unit =
        if (downloadState?.isComplete == true) ({ onInstallDownloaded(packageName) }) else onAction
    val neutral = downloadState == null && actionKind == AppActionKind.OPEN
    AppCompactButton(
        text = buttonText,
        onClick = click,
        enabled = enabled,
        modifier = modifier,
        colors = if (neutral) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColorsPrimary(),
        minHeight = minHeight,
        insideMargin = insideMargin,
    )
}

internal fun contrastRatio(c1: Color, c2: Color): Float {
    val l1 = c1.luminance()
    val l2 = c2.luminance()
    val max = maxOf(l1, l2)
    val min = minOf(l1, l2)
    return (max + 0.05f) / (min + 0.05f)
}

internal fun contrastColor(foreground: Color, background: Color): Color {
    if (contrastRatio(foreground, background) >= 3.0f) {
        return foreground
    }
    return if (background.luminance() > 0.5f) Color.Black else Color.White
}
