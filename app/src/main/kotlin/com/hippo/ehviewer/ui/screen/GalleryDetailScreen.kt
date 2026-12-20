package com.hippo.ehviewer.ui.screen

import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.collection.SieveCache
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.fastJoinToString
import androidx.lifecycle.viewModelScope
import com.ehviewer.core.data.model.findBaseInfo
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.files.delete
import com.ehviewer.core.files.toOkioPath
import com.ehviewer.core.i18n.R
import com.ehviewer.core.model.BaseGalleryInfo
import com.ehviewer.core.model.GalleryDetail
import com.ehviewer.core.model.GalleryInfo
import com.ehviewer.core.ui.component.BlurredBar
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.blurBackdropSource
import com.ehviewer.core.ui.component.rememberBlurBackdrop
import com.ehviewer.core.ui.util.LocalWindowSizeClass
import com.ehviewer.core.ui.util.isExpanded
import com.ehviewer.core.ui.util.launchInVM
import com.ehviewer.core.ui.util.rememberInVM
import com.ehviewer.core.util.launchIO
import com.ehviewer.core.util.logcat
import com.ehviewer.core.util.withIOContext
import com.hippo.ehviewer.EhDB
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.client.EhEngine
import com.hippo.ehviewer.client.EhUrl
import com.hippo.ehviewer.client.EhUtils
import com.hippo.ehviewer.client.data.fillInfo
import com.hippo.ehviewer.coil.justDownload
import com.hippo.ehviewer.download.DownloadManager
import com.hippo.ehviewer.ktbuilder.executeIn
import com.hippo.ehviewer.ktbuilder.imageRequest
import com.hippo.ehviewer.spider.SpiderDen
import com.hippo.ehviewer.ui.MainActivity
import com.hippo.ehviewer.ui.Screen
import com.hippo.ehviewer.ui.main.GalleryDetailErrorTip
import com.hippo.ehviewer.ui.main.NavigationIcon
import com.hippo.ehviewer.ui.navToReader
import com.hippo.ehviewer.ui.openBrowser
import com.hippo.ehviewer.ui.tools.awaitConfirmationOrCancel
import com.hippo.ehviewer.ui.tools.awaitSelectAction
import com.hippo.ehviewer.ui.tools.awaitSelectTags
import com.hippo.ehviewer.util.AppHelper
import com.hippo.ehviewer.util.awaitActivityResult
import com.hippo.ehviewer.util.bgWork
import com.hippo.ehviewer.util.displayString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.serialization.Serializable
import moe.tarsin.coroutines.runSuspendCatching
import moe.tarsin.snackbar
import moe.tarsin.tip
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Refresh
import top.yukonga.miuix.kmp.icon.symbol.Share
import top.yukonga.miuix.kmp.theme.MiuixTheme

typealias VoteTag = suspend GalleryDetail.(String, Int) -> Unit

val detailCache = SieveCache<Long, GalleryDetail>(25)

@Serializable
sealed interface GalleryDetailScreenArgs

@Serializable
data class GalleryInfoArgs(
    val galleryInfo: BaseGalleryInfo,
) : GalleryDetailScreenArgs

@Serializable
data class TokenArgs(
    val gid: Long,
    val token: String,
    val page: Int = 0,
) : GalleryDetailScreenArgs

@Destination<RootGraph>
@Composable
fun AnimatedVisibilityScope.GalleryDetailScreen(args: GalleryDetailScreenArgs, navigator: DestinationsNavigator) = Screen(navigator) {
    val (gid, token) = remember(args) {
        when (args) {
            is GalleryInfoArgs -> with(args.galleryInfo) { gid to token }
            is TokenArgs -> args.gid to args.token
        }
    }
    val galleryDetailUrl = remember(gid, token) { EhUrl.getGalleryDetailUrl(gid, token) }
    contextOf<MainActivity>().ProvideAssistContent(galleryDetailUrl)

    var galleryInfo by rememberInVM {
        val casted = args as? GalleryInfoArgs
        mutableStateOf<GalleryInfo?>(casted?.galleryInfo)
    }

    var getDetailError by rememberSaveable { mutableStateOf("") }
    val scrollBehavior = MiuixScrollBehavior()

    (galleryInfo as? GalleryDetail)?.apply {
        rememberInVM(this) {
            if (Settings.preloadThumbAggressively.value) {
                previewList.forEach {
                    imageRequest(it) { justDownload() }.executeIn(viewModelScope)
                }
            }
        }
    }

    if (galleryInfo !is GalleryDetail && getDetailError.isBlank()) {
        LaunchedEffect(Unit) {
            val galleryDetail = detailCache[gid]
                ?: runSuspendCatching {
                    withIOContext { EhEngine.getGalleryDetail(galleryDetailUrl) }
                }.onSuccess { galleryDetail ->
                    detailCache[galleryDetail.gid] = galleryDetail
                }.onFailure { e ->
                    galleryInfo?.let { EhDB.putHistoryInfo(it) }
                    getDetailError = e.displayString()
                }.getOrNull()
            galleryDetail?.let {
                EhDB.putHistoryInfo(it)
                galleryInfo = it
            }
        }
    }

    val voteTag: VoteTag = { tag, vote ->
        runSuspendCatching {
            EhEngine.voteTag(apiUid, apiKey, gid, token, tag, vote)
        }.onSuccess { result ->
            val new = copy(tagGroups = result).apply { fillInfo() }
            detailCache[gid] = new
            galleryInfo = new
            tip(R.string.tag_vote_successfully)
        }.onFailure { e ->
            tip(e.displayString())
        }
    }

    val signInFirst = stringResource(R.string.sign_in_first)
    val addTag = stringResource(id = R.string.action_add_tag)
    val refresh = stringResource(id = R.string.refresh)
    val clearCache = stringResource(id = R.string.clear_image_cache)
    val cacheCleared = stringResource(R.string.image_cache_cleared)
    val openInBrowser = stringResource(id = R.string.open_in_other_app)
    val exportArchive = stringResource(id = R.string.export_as_archive)
    val exportSuccess = stringResource(id = R.string.export_as_archive_success)
    val exportFailed = stringResource(id = R.string.export_as_archive_failed)
    val windowSizeClass = LocalWindowSizeClass.current
    val title = galleryInfo?.let { EhUtils.getSuitableTitle(it) }.orEmpty()
    val backdrop = rememberBlurBackdrop()
    Scaffold(
        topBar = {
            BlurredBar(
                backdrop = backdrop,
                scrollBehavior = scrollBehavior,
            ) {
                TopAppBar(
                    title = title,
                    largeTitle = title,
                    navigationIcon = { NavigationIcon() },
                    scrollBehavior = scrollBehavior,
                    color = if (backdrop != null) Color.Transparent else MiuixTheme.colorScheme.surface,
                    actions = {
                        IconButton(
                            onClick = {
                                AppHelper.share(contextOf<MainActivity>(), galleryDetailUrl)
                                // In case the link is copied to the clipboard
                                Settings.clipboardTextHashCode = galleryDetailUrl.hashCode()
                            },
                        ) {
                            MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Share, contentDescription = null)
                        }
                        if (windowSizeClass.isExpanded) {
                            IconButton(
                                onClick = {
                                    val detail = galleryInfo as? GalleryDetail ?: return@IconButton
                                    launchIO {
                                        if (detail.apiUid < 0) {
                                            snackbar(signInFirst)
                                        } else {
                                            val tags = awaitSelectTags()
                                            if (tags.isNotEmpty()) {
                                                val text = tags.fastJoinToString(",")
                                                detail.voteTag(text, 1)
                                            }
                                        }
                                    }
                                },
                            ) {
                                MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Add, contentDescription = null)
                            }
                            IconButton(
                                onClick = {
                                    // Invalidate cache
                                    detailCache.remove(gid)

                                    // Trigger recompose
                                    galleryInfo = galleryInfo?.findBaseInfo()
                                    getDetailError = ""
                                },
                            ) {
                                MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Refresh, contentDescription = null)
                            }
                        }
                        IconButton(
                            onClick = {
                                launchIO {
                                    awaitSelectAction {
                                        if (!windowSizeClass.isExpanded) {
                                            onSelect(addTag) {
                                                val detail = galleryInfo as? GalleryDetail ?: return@onSelect
                                                if (detail.apiUid < 0) {
                                                    snackbar(signInFirst)
                                                } else {
                                                    val tags = awaitSelectTags()
                                                    if (tags.isNotEmpty()) {
                                                        val text = tags.fastJoinToString(",")
                                                        detail.voteTag(text, 1)
                                                    }
                                                }
                                            }
                                            onSelect(refresh) {
                                                detailCache.remove(gid)
                                                galleryInfo = galleryInfo?.findBaseInfo()
                                                getDetailError = ""
                                            }
                                        }
                                        onSelect(clearCache) {
                                            val gd = galleryInfo as? GalleryDetail ?: return@onSelect
                                            awaitConfirmationOrCancel(
                                                confirmText = R.string.clear_all,
                                                title = R.string.clear_image_cache,
                                            ) {
                                                Text(text = stringResource(id = R.string.clear_image_cache_confirm))
                                            }
                                            SpiderDen(gd).clearCache()
                                            snackbar(cacheCleared)
                                        }
                                        onSelect(openInBrowser) {
                                            openBrowser(galleryDetailUrl)
                                        }
                                        onSelect(exportArchive) {
                                            val downloadInfo = DownloadManager.getDownloadInfo(gid)
                                            val canExport = downloadInfo?.state == DownloadInfo.STATE_FINISH
                                            if (!canExport) {
                                                awaitConfirmationOrCancel(
                                                    showCancelButton = false,
                                                    text = { Text(text = stringResource(id = R.string.download_gallery_first)) },
                                                )
                                            } else {
                                                val info = galleryInfo ?: return@onSelect
                                                val uri = awaitActivityResult(
                                                    CreateDocument("application/vnd.comicbook+zip"),
                                                    EhUtils.getSuitableTitle(info) + ".cbz",
                                                )
                                                val dirname = downloadInfo.dirname
                                                if (uri != null && dirname != null) {
                                                    val file = uri.toOkioPath()
                                                    val msg = runSuspendCatching {
                                                        bgWork {
                                                            withIOContext {
                                                                SpiderDen(info, dirname).exportAsCbz(file)
                                                            }
                                                        }
                                                        exportSuccess
                                                    }.getOrElse {
                                                        logcat(it)
                                                        file.delete()
                                                        exportFailed
                                                    }
                                                    snackbar(message = msg)
                                                }
                                            }
                                        }
                                    }()
                                }
                            },
                        ) {
                            MiuixSymbolIcon(symbol = MiuixIcons.Symbol.More, contentDescription = stringResource(R.string.more_actions))
                        }
                    },
                )
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blurBackdropSource(backdrop),
        ) {
            val gi = galleryInfo
            if (gi != null) {
                if (args is TokenArgs && args.page != 0) {
                    val from = stringResource(id = R.string.read_from, args.page)
                    val read = stringResource(id = R.string.read)
                    launchInVM {
                        val result = snackbar(from, read, true)
                        if (result == SnackbarResult.ActionPerformed) {
                            navToReader(gi.findBaseInfo(), args.page)
                        }
                    }
                }
                GalleryDetailContent(
                    galleryInfo = gi,
                    contentPadding = contentPadding,
                    getDetailError = getDetailError,
                    onRetry = { getDetailError = "" },
                    voteTag = voteTag,
                    modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                )
            } else if (getDetailError.isNotBlank()) {
                GalleryDetailErrorTip(error = getDetailError, onClick = { getDetailError = "" })
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    InfiniteProgressIndicator()
                }
            }
        }
    }
}
