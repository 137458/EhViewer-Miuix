package com.hippo.ehviewer.ui.screen

import android.net.Uri
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ehviewer.core.files.toOkioPath
import com.ehviewer.core.i18n.R
import com.ehviewer.core.ui.component.BlurredBar
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.blurBackdropSource
import com.ehviewer.core.ui.component.rememberBlurBackdrop
import com.ehviewer.core.ui.util.readableWidth
import com.ehviewer.core.ui.util.snackBarPadding
import com.ehviewer.core.util.launch
import com.ehviewer.core.util.withIOContext
import com.hippo.ehviewer.client.data.ListUrlBuilder
import com.hippo.ehviewer.client.data.ListUrlBuilder.Companion.MODE_IMAGE_SEARCH
import com.hippo.ehviewer.ui.Screen
import com.hippo.ehviewer.ui.main.ImageSearch
import com.hippo.ehviewer.ui.main.NavigationIcon
import com.hippo.ehviewer.util.pickVisualMedia
import com.hippo.ehviewer.util.sha1
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import moe.tarsin.coroutines.runSuspendCatching
import moe.tarsin.navigate
import moe.tarsin.snackbar
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Destination<RootGraph>
@Composable
fun AnimatedVisibilityScope.ImageSearchScreen(navigator: DestinationsNavigator) = Screen(navigator) {
    val selectImageFirst = stringResource(R.string.select_image_first)
    val imageSearchFailed = stringResource(R.string.error_something_wrong_happened)
    val marginH = dimensionResource(id = com.hippo.ehviewer.R.dimen.gallery_list_margin_h)
    val marginV = dimensionResource(id = com.hippo.ehviewer.R.dimen.gallery_list_margin_v)
    var imageUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val backdrop = rememberBlurBackdrop()

    Scaffold(
        topBar = {
            BlurredBar(
                backdrop = backdrop,
            ) {
                TopAppBar(
                    title = stringResource(id = R.string.image_search),
                    navigationIcon = { NavigationIcon() },
                    color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    val uri = imageUri
                    if (uri != null) {
                        launch {
                            // 读取图片内容计算 sha1 可能因权限撤销 / 文件被删除而抛异常，不能让它逃出协程
                            runSuspendCatching {
                                ListUrlBuilder(
                                    mode = MODE_IMAGE_SEARCH,
                                    hash = withIOContext { uri.toOkioPath().sha1() },
                                ).asDst()
                            }.onSuccess { navigate(it) }
                                .onFailure { snackbar(imageSearchFailed) }
                        }
                    } else {
                        launch { snackbar(selectImageFirst) }
                    }
                },
                modifier = Modifier.snackBarPadding(),
            ) {
                MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Search, contentDescription = null)
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .blurBackdropSource(backdrop),
            contentAlignment = Alignment.TopCenter,
        ) {
            Card(
                modifier = Modifier
                    .readableWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        paddingValues = contentPadding + PaddingValues(marginH, marginV),
                    ).padding(
                        vertical = dimensionResource(id = com.hippo.ehviewer.R.dimen.search_layout_margin_v),
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(
                        horizontal = dimensionResource(id = com.hippo.ehviewer.R.dimen.search_category_padding_h),
                        vertical = dimensionResource(id = com.hippo.ehviewer.R.dimen.search_category_padding_v),
                    ).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(id = R.string.search_image),
                        modifier = Modifier.height(dimensionResource(id = com.hippo.ehviewer.R.dimen.search_category_title_height)),
                        fontWeight = FontWeight.Bold,
                    )
                    ImageSearch(
                        image = imageUri,
                        onSelectImage = {
                            launch { imageUri = pickVisualMedia(ImageOnly) }
                        },
                    )
                }
            }
        }
    }
}
