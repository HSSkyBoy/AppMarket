package top.app.market.ui.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import top.app.market.domain.model.update.AppReleaseInfo
import top.app.market.resources.Res
import top.app.market.resources.update_default_release_notes
import top.app.market.resources.update_dialog_title
import top.app.market.resources.update_download_mirror
import top.app.market.resources.update_download_official
import top.app.market.resources.update_later
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.layout.DialogButtonBarDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowDialog

@Composable
fun AppUpdateDialog(
    releaseInfo: AppReleaseInfo?,
    onDownload: (url: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var retained by remember { mutableStateOf(releaseInfo) }
    LaunchedEffect(releaseInfo) {
        if (releaseInfo != null) retained = releaseInfo
    }
    val displayInfo = releaseInfo ?: retained ?: return

    WindowDialog(
        show = releaseInfo != null,
        title = stringResource(Res.string.update_dialog_title, displayInfo.versionName),
        onDismissRequest = onDismiss,
        customContent = {
            SelectionContainer(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = displayInfo.releaseNotes.ifBlank { stringResource(Res.string.update_default_release_notes) },
                    color = COUITheme.colorScheme.labelPrimary,
                    style = COUITheme.textStyles.bodyM,
                )
            }
        },
    ) {
        DialogButtonBar(
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.update_later),
                onClick = onDismiss,
            ),
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.update_download_mirror),
                recommended = true,
                onClick = {
                    onDownload(displayInfo.mirrorDownloadUrl)
                    onDismiss()
                },
            ),
            neutral = DialogButtonBarAction(
                text = stringResource(Res.string.update_download_official),
                onClick = {
                    onDownload(displayInfo.downloadUrl)
                    onDismiss()
                },
            ),
            neutralColors = DialogButtonBarDefaults.buttonColors(),
        )
    }
}
