package eu.kanade.tachiyomi.ui.reader

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ehviewer.core.i18n.R
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.UiIcon
import com.ehviewer.core.ui.component.UiIconRenderer
import moe.tarsin.kt.andThen
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Copy
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.FileDownloads
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.icon.symbol.Show
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ReaderPageSheetMeta(
    retry: () -> Unit,
    retryOrigin: () -> Unit,
    share: () -> Unit,
    copy: () -> Unit,
    save: () -> Unit,
    saveTo: () -> Unit,
    searchByImage: (() -> Unit)? = null,
    showAds: (() -> Unit)?,
    dismiss: () -> Unit,
) {
    @Composable
    fun Item(icon: UiIcon, @StringRes text: Int, onClick: () -> Unit) = Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick andThen dismiss)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UiIconRenderer(icon = icon, contentDescription = null, tint = MiuixTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.size(32.dp))
        Text(text = stringResource(id = text), style = MiuixTheme.textStyles.body1)
    }
    Column(modifier = Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        showAds?.let { Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Show), text = R.string.show_blocked_image, onClick = it) }
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Refresh), text = R.string.refresh, onClick = retry)
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Show), text = R.string.view_original, onClick = retryOrigin)
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Share), text = R.string.action_share, onClick = share)
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Copy), text = R.string.action_copy, onClick = copy)
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Download), text = R.string.action_save, onClick = save)
        Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.FileDownloads), text = R.string.action_save_to, onClick = saveTo)
        searchByImage?.let {
            Item(icon = UiIcon.Symbol(MiuixIcons.Symbol.Search), text = R.string.image_search, onClick = it)
        }
    }
}
