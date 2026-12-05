package top.app.market.ui.navigation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import top.app.market.domain.model.market.MarketLink
import top.app.market.domain.repository.MarketLinkResolver
import top.app.market.domain.repository.UpdatePreferencesRepository
import top.app.market.platform.UiPlatform
import top.app.market.resources.Res
import top.app.market.resources.cancel
import top.app.market.resources.clipboard_link_generic_source
import top.app.market.resources.clipboard_link_message
import top.app.market.resources.clipboard_link_title
import top.app.market.resources.open
import top.app.market.ui.util.appSourceLabel
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.window.WindowDialog

/**
 * 窗口獲得焦點時讀取剪貼板（Android 10 起只有獲得焦點的視窗才能讀），
 * 識別到商店連結且之前沒問過就彈窗詢問是否打開。
 */
@Composable
internal fun ClipboardLinkPrompt(onOpen: (MarketLink) -> Unit) {
    val uiPlatform = koinInject<UiPlatform>()
    val prefs = koinInject<UpdatePreferencesRepository>()
    val resolver = koinInject<MarketLinkResolver>()
    val detectEnabled by prefs.detectClipboardLinks.collectAsStateWithLifecycle()
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    var pending by remember { mutableStateOf<MarketLink?>(null) }

    LaunchedEffect(windowFocused, detectEnabled) {
        if (!windowFocused || !detectEnabled) return@LaunchedEffect
        val text = withContext(Dispatchers.Default) { uiPlatform.readNewClipboardText() }
            ?: return@LaunchedEffect
        val link = resolver.resolve(text) ?: return@LaunchedEffect
        val key = link.toUnifiedUri()
        if (key == prefs.lastClipboardLink()) return@LaunchedEffect
        prefs.setLastClipboardLink(key)
        pending = link
    }

    val link = pending
    WindowDialog(
        show = link != null,
        title = stringResource(Res.string.clipboard_link_title),
        onDismissRequest = { pending = null },
    ) {
        if (link == null) return@WindowDialog
        val sourceName = link.source?.let { appSourceLabel(it) }
            ?: stringResource(Res.string.clipboard_link_generic_source)
        val target = link.packageName.ifBlank { "#${link.storeAppId}" }
        Text(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 320.dp)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            text = stringResource(Res.string.clipboard_link_message, sourceName, target),
            color = COUITheme.colorScheme.labelPrimary,
            style = COUITheme.textStyles.bodyM,
        )
        DialogButtonBar(
            negative = DialogButtonBarAction(
                text = stringResource(Res.string.cancel),
                onClick = { pending = null },
            ),
            positive = DialogButtonBarAction(
                text = stringResource(Res.string.open),
                recommended = true,
                onClick = {
                    pending = null
                    onOpen(link)
                },
            ),
        )
    }
}
