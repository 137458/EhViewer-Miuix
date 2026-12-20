package com.hippo.ehviewer.ui.screen

import android.content.Context
import android.view.ViewConfiguration
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.fork.SwipeToDismissBox
import androidx.compose.material3.fork.SwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import arrow.core.partially1
import com.ehviewer.core.database.model.DownloadInfo
import com.ehviewer.core.i18n.R
import com.ehviewer.core.model.TagNamespace
import com.ehviewer.core.ui.component.DismissDeleteBackground
import com.ehviewer.core.ui.component.FAB_ANIMATE_TIME
import com.ehviewer.core.ui.component.FabLayout
import com.ehviewer.core.ui.component.FastScrollLazyColumn
import com.ehviewer.core.ui.component.FastScrollLazyVerticalGrid
import com.ehviewer.core.ui.component.FastScrollLazyVerticalStaggeredGrid
import com.ehviewer.core.ui.component.LocalSideSheetState
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.ProvideSideSheetContent
import com.ehviewer.core.ui.component.SquircleShape
import com.ehviewer.core.ui.component.UiIcon
import com.ehviewer.core.ui.component.UiIconRenderer
import com.ehviewer.core.ui.component.dismissDeleteAction
import com.ehviewer.core.ui.icons.EhIcons
import com.ehviewer.core.ui.icons.big.Download
import com.ehviewer.core.ui.icons.filled.Shuffle
import com.ehviewer.core.ui.util.HapticFeedbackType
import com.ehviewer.core.ui.util.WindowLayout
import com.ehviewer.core.ui.util.asyncState
import com.ehviewer.core.ui.util.ifTrueThen
import com.ehviewer.core.ui.util.rememberHapticFeedback
import com.ehviewer.core.ui.util.rememberInVM
import com.ehviewer.core.ui.util.takeAndClear
import com.ehviewer.core.ui.util.thenIf
import com.ehviewer.core.util.launch
import com.ehviewer.core.util.launchIO
import com.ehviewer.core.util.mapToLongArray
import com.ehviewer.core.util.onEachLatest
import com.ehviewer.core.util.withNonCancellableContext
import com.ehviewer.core.util.withUIContext
import com.hippo.ehviewer.EhDB
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.asMutableState
import com.hippo.ehviewer.client.EhTagDatabase
import com.hippo.ehviewer.collectAsState
import com.hippo.ehviewer.download.DownloadManager
import com.hippo.ehviewer.download.DownloadService
import com.hippo.ehviewer.download.DownloadsFilterMode
import com.hippo.ehviewer.download.SortMode
import com.hippo.ehviewer.ui.DrawerHandle
import com.hippo.ehviewer.ui.Screen
import com.hippo.ehviewer.ui.collectConfiguredThumbColumns
import com.hippo.ehviewer.ui.confirmRemoveDownloadRange
import com.hippo.ehviewer.ui.destinations.HistoryScreenDestination
import com.hippo.ehviewer.ui.main.DownloadCard
import com.hippo.ehviewer.ui.main.GalleryInfoGridItem
import com.hippo.ehviewer.ui.navToReader
import com.hippo.ehviewer.ui.showMoveDownloadLabelList
import com.hippo.ehviewer.ui.tools.DialogState
import com.hippo.ehviewer.ui.tools.awaitConfirmationOrCancel
import com.hippo.ehviewer.ui.tools.awaitInputText
import com.hippo.ehviewer.ui.tools.awaitSelectAction
import com.hippo.ehviewer.ui.tools.awaitSelectItemWithCheckBox
import com.hippo.ehviewer.ui.tools.awaitSingleChoice
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import moe.tarsin.navigate
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Add
import top.yukonga.miuix.kmp.icon.symbol.Delete
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.Edit
import top.yukonga.miuix.kmp.icon.symbol.Filter
import top.yukonga.miuix.kmp.icon.symbol.GridView
import top.yukonga.miuix.kmp.icon.symbol.ListView
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.MoveFile
import top.yukonga.miuix.kmp.icon.symbol.Pause
import top.yukonga.miuix.kmp.icon.symbol.Play
import top.yukonga.miuix.kmp.icon.symbol.SelectAll
import top.yukonga.miuix.kmp.icon.symbol.Settings
import top.yukonga.miuix.kmp.icon.symbol.Sort1
import top.yukonga.miuix.kmp.menu.WindowIconDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Destination<RootGraph>
@Composable
fun AnimatedVisibilityScope.DownloadsScreen(navigator: DestinationsNavigator) = Screen(navigator) {
    var gridView by Settings.gridView.asMutableState()
    var sortMode by Settings.downloadSortMode.asMutableState()
    val filterMode by Settings.downloadFilterMode.collectAsState { DownloadsFilterMode.from(it) }
    val showProgress by Settings.showReadingProgress.collectAsState()
    var filterState by rememberSerializable { mutableStateOf(DownloadsFilterState(filterMode, Settings.recentDownloadLabel.value)) }
    var invalidateKey by rememberSaveable { mutableStateOf(false) }
    var isLoading by rememberSaveable { mutableStateOf(true) }
    var searchBarExpanded by rememberSaveable { mutableStateOf(false) }
    var searchBarOffsetY by remember { mutableIntStateOf(0) }
    val animateItems by Settings.animateItems.collectAsState()

    var fabExpanded by remember { mutableStateOf(false) }
    var fabHidden by remember { mutableStateOf(false) }
    val checkedInfoMap = remember { mutableStateMapOf<Long, DownloadInfo>() }
    val selectMode by rememberUpdatedState(checkedInfoMap.isNotEmpty())
    DrawerHandle(!selectMode && !searchBarExpanded)

    val density = LocalDensity.current
    val canTranslate = Settings.showTagTranslations.value && EhTagDatabase.translatable && EhTagDatabase.initialized
    val ehTags = EhTagDatabase.takeIf { canTranslate }
    fun getTranslation(tag: String) = ehTags?.run {
        getTranslation(TagNamespace.Artist.prefix, tag) ?: getTranslation(TagNamespace.Cosplayer.prefix, tag)
    } ?: tag
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    val allName = stringResource(R.string.download_all)
    val defaultName = stringResource(R.string.default_download_label_name)
    val unknownName = stringResource(R.string.unknown_artists)
    val emptyLabelName = when (filterMode) {
        DownloadsFilterMode.ARTIST -> unknownName
        DownloadsFilterMode.CUSTOM -> defaultName
    }
    val title = stringResource(
        R.string.scene_download_title,
        with(filterState) {
            when (label) {
                "" -> allName
                null -> emptyLabelName
                else -> if (mode == DownloadsFilterMode.ARTIST) getTranslation(label) else label
            }
        },
    )
    val hint = stringResource(R.string.search_bar_hint, title)
    val list = if (DownloadManager.isInitialized) {
        remember(filterState, invalidateKey) {
            DownloadManager.downloadInfoList.filterTo(mutableStateListOf()) { info ->
                filterState.take(info)
            }
        }
    } else {
        remember { mutableStateListOf() }
    }
    // 加载态计时不再塞进 remember：remember 内启动协程会在重组被丢弃时留下野协程
    LaunchedEffect(filterState, invalidateKey) {
        if (DownloadManager.isInitialized) {
            delay(200)
            isLoading = false
        }
    }

    val newLabel = stringResource(R.string.new_label_title)
    val renameLabel = stringResource(R.string.rename_label_title)
    val labelsStr = stringResource(R.string.download_labels)
    val labelEmpty = stringResource(R.string.label_text_is_empty)
    val defaultInvalid = stringResource(R.string.label_text_is_invalid)
    val labelExists = stringResource(R.string.label_text_exist)
    val downloadsCountGroupByArtist by rememberInVM { EhDB.downloadsCountByArtist }.collectAsStateWithLifecycle(emptyMap())
    val downloadsCountGroupByLabel by rememberInVM { EhDB.downloadsCountByLabel }.collectAsStateWithLifecycle(emptyMap())
    val downloadsCount = when (filterMode) {
        DownloadsFilterMode.CUSTOM -> downloadsCountGroupByLabel
        DownloadsFilterMode.ARTIST -> downloadsCountGroupByArtist
    }
    val artistList = remember(downloadsCountGroupByArtist) {
        downloadsCountGroupByArtist.keys.mapNotNull { artist -> artist?.let { it to it } }
    }
    val labelList by remember {
        derivedStateOf {
            DownloadManager.labelList.map { it.id!! to it.label }
        }
    }
    val groupList = when (filterMode) {
        DownloadsFilterMode.CUSTOM -> labelList
        DownloadsFilterMode.ARTIST -> artistList
    }
    val totalCount = remember(downloadsCountGroupByLabel) { downloadsCountGroupByLabel.values.sum() }

    fun switchLabel(label: String?) {
        Settings.recentDownloadLabel.value = label
        filterState = filterState.copy(label = label)
        fabHidden = false
    }

    LaunchedEffect(filterState) {
        searchBarOffsetY = 0
    }

    ProvideSideSheetContent { drawerState ->
        fun closeSheet() = launch { drawerState.close() }
        SmallTopAppBar(
            title = labelsStr,
            color = Color.Transparent,
            defaultWindowInsetsPadding = false,
            actions = {
                if (DownloadsFilterMode.CUSTOM == filterMode) {
                    IconButton(
                        onClick = {
                            launch {
                                val text = awaitInputText(title = newLabel, hint = labelsStr) { text ->
                                    when {
                                        text.isBlank() -> raise(labelEmpty)
                                        text == defaultName -> raise(defaultInvalid)
                                        DownloadManager.containLabel(text) -> raise(labelExists)
                                    }
                                }
                                DownloadManager.addLabel(text)
                            }
                        },
                    ) {
                        MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Add, contentDescription = stringResource(R.string.new_label_title))
                    }
                    val letMeSelect = stringResource(R.string.let_me_select)
                    IconButton(
                        onClick = {
                            launch {
                                val selected = if (!Settings.hasDefaultDownloadLabel) {
                                    0
                                } else {
                                    DownloadManager.labelList.indexOfFirst { it.label == Settings.defaultDownloadLabel } + 2
                                }
                                awaitSelectAction(R.string.default_download_label, selected) {
                                    onSelect(letMeSelect) {
                                        Settings.hasDefaultDownloadLabel = false
                                    }
                                    onSelect(defaultName) {
                                        Settings.hasDefaultDownloadLabel = true
                                        Settings.defaultDownloadLabel = null
                                    }
                                    DownloadManager.labelList.forEach { (label) ->
                                        onSelect(label) {
                                            Settings.hasDefaultDownloadLabel = true
                                            Settings.defaultDownloadLabel = label
                                        }
                                    }
                                }()
                            }
                        },
                    ) {
                        MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Download, contentDescription = stringResource(R.string.default_download_label))
                    }
                }
                val custom = stringResource(R.string.select_grouping_mode_custom)
                val artist = stringResource(R.string.select_grouping_mode_artist)
                IconButton(
                    onClick = {
                        launch {
                            awaitSelectAction(R.string.select_grouping_mode) {
                                val select = { mode: DownloadsFilterMode ->
                                    filterState = filterState.copy(mode = mode, label = "")
                                    Settings.downloadFilterMode.value = mode.flag
                                    Settings.recentDownloadLabel.value = ""
                                }
                                onSelect(custom) { select(DownloadsFilterMode.CUSTOM) }
                                onSelect(artist) { select(DownloadsFilterMode.ARTIST) }
                            }()
                        }
                    },
                ) {
                    MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Settings, contentDescription = stringResource(R.string.select_grouping_mode))
                }
            },
        )

        val dialogState by rememberUpdatedState(contextOf<DialogState>())
        val labelsListState = rememberLazyListState()
        val editEnable = DownloadsFilterMode.CUSTOM == filterMode
        val hapticFeedback = rememberHapticFeedback()
        val reorderableLabelState = rememberReorderableLazyListState(labelsListState) { from, to ->
            val fromPosition = from.index - 2
            val toPosition = to.index - 2
            val list = DownloadManager.labelList
            if (fromPosition in list.indices && toPosition in list.indices) {
                list.apply { add(toPosition, removeAt(fromPosition)) }
                hapticFeedback.performHapticFeedback(HapticFeedbackType.MOVE)
            }
        }
        var fromIndex by remember { mutableIntStateOf(-1) }
        // 有意的设计差异：下载标签是可拖拽排序的单选列表，不是设置项分组，因此不套 Card，
        // 选中态由行底色表达；与设置页的 Card 分组是两套语义，不要按"缺 Card"处理。
        FastScrollLazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            state = labelsListState,
            // 侧栏容器已消费 systemBars 底部 inset，此处不再重复消费
        ) {
            item {
                val selected = filterState.label == ""
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clip(SquircleShape(8.dp))
                        .background(
                            if (selected) {
                                MiuixTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                        )
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                switchLabel("")
                                closeSheet()
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$allName [$totalCount]",
                        color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1,
                    )
                }
            }
            item {
                val selected = filterState.label == null
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .clip(SquircleShape(8.dp))
                        .background(
                            if (selected) {
                                MiuixTheme.colorScheme.primaryContainer
                            } else {
                                Color.Transparent
                            },
                        )
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = {
                                switchLabel(null)
                                closeSheet()
                            },
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "$emptyLabelName [${downloadsCount.getOrDefault(null, 0)}]",
                        color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
                        style = MiuixTheme.textStyles.body1,
                    )
                }
            }

            itemsIndexed(groupList, key = { _, (id) -> id }) { itemIndex, (id, label) ->
                val index by rememberUpdatedState(itemIndex)
                val item by rememberUpdatedState(label)
                ReorderableItem(
                    reorderableLabelState,
                    id,
                    enabled = editEnable,
                    animateItemModifier = Modifier.thenIf(animateItems) { animateItem() },
                ) { isDragging ->
                    // Not using rememberSwipeToDismissBoxState to prevent LazyColumn from reusing it
                    // SQLite may reuse ROWIDs from previously deleted rows so they'll have the same key
                    val dismissState = remember { SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold) }
                    val deleteAction: suspend () -> Unit = {
                        dialogState.runCatching {
                            awaitConfirmationOrCancel(confirmText = R.string.delete) {
                                Text(text = stringResource(R.string.delete_label, item))
                            }
                        }.onSuccess {
                            DownloadManager.deleteLabel(item)
                            when (filterState.label) {
                                item -> switchLabel("")
                                null -> invalidateKey = !invalidateKey
                            }
                        }.onFailure {
                            dismissState.reset()
                        }
                    }
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = { DismissDeleteBackground() },
                        modifier = Modifier.dismissDeleteAction(
                            label = stringResource(id = R.string.delete),
                            onDelete = { launch { deleteAction() } },
                        ),
                        enableDismissFromStartToEnd = false,
                        gesturesEnabled = editEnable,
                        onDismiss = { deleteAction() },
                    ) {
                        val selected = filterState.label == item
                        val name = if (filterMode == DownloadsFilterMode.ARTIST) getTranslation(label) else label
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .clip(SquircleShape(8.dp))
                                .background(
                                    if (selected) {
                                        MiuixTheme.colorScheme.primaryContainer
                                    } else if (isDragging) {
                                        MiuixTheme.colorScheme.surfaceContainer
                                    } else {
                                        Color.Transparent
                                    },
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = {
                                        switchLabel(item)
                                        closeSheet()
                                    },
                                )
                                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "$name [${downloadsCount.getOrDefault(item, 0)}]",
                                color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
                                style = MiuixTheme.textStyles.body1,
                                modifier = Modifier.weight(1f),
                            )
                            if (editEnable) {
                                IconButton(
                                    onClick = {
                                        launch {
                                            val new = awaitInputText(initial = item, title = renameLabel, hint = labelsStr) { text ->
                                                when {
                                                    text.isBlank() -> raise(labelEmpty)
                                                    text == defaultName -> raise(defaultInvalid)
                                                    text != item && DownloadManager.containLabel(text) -> raise(labelExists)
                                                }
                                            }
                                            DownloadManager.renameLabel(item, new)
                                            if (filterState.label == item) {
                                                switchLabel(new)
                                            }
                                        }
                                    },
                                ) {
                                    MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Edit, contentDescription = renameLabel)
                                }
                                IconButton(
                                    onClick = {},
                                    modifier = Modifier.draggableHandle(
                                        onDragStarted = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.START)
                                            fromIndex = index
                                        },
                                        onDragStopped = {
                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.END)
                                            if (fromIndex != -1) {
                                                if (fromIndex != index) {
                                                    val range = if (fromIndex < index) fromIndex..index else index..fromIndex
                                                    val toUpdate = DownloadManager.labelList.slice(range)
                                                    toUpdate.zip(range).forEach { it.first.position = it.second }
                                                    launchIO { EhDB.updateDownloadLabel(toUpdate) }
                                                }
                                                fromIndex = -1
                                            }
                                        },
                                    ),
                                ) {
                                    MiuixSymbolIcon(symbol = MiuixIcons.Symbol.Sort1, contentDescription = stringResource(id = R.string.sort_by))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val searchFieldState = rememberTextFieldState()
    class DownloadLabelSuggestion(private val label: String) : Suggestion() {
        override val keyword = LABEL_PREFIX + label
        override fun onClick() {
            searchFieldState.setTextAndPlaceCursorAtEnd(keyword)
            searchBarExpanded = false
            switchLabel(label)
        }
    }
    SearchBarScreen(
        onApplySearch = { filterState = filterState.copy(keyword = it) },
        expanded = searchBarExpanded,
        onExpandedChange = {
            searchBarExpanded = it
            fabHidden = it
            if (it) checkedInfoMap.clear()
        },
        title = title,
        searchFieldHint = hint,
        searchFieldState = searchFieldState,
        suggestionProvider = { query ->
            val label = query.substringAfter(LABEL_PREFIX, "")
            if (label.isEmpty()) {
                emptyList()
            } else {
                EhDB.searchDownloadLabel(label, 10).map(::DownloadLabelSuggestion)
            }
        },
        searchBarOffsetY = { searchBarOffsetY },
        trailingIcon = {
            val sideSheetState = LocalSideSheetState.current
            IconButton(onClick = { gridView = !gridView }) {
                val icon = if (gridView) {
                    UiIcon.Symbol(MiuixIcons.Symbol.ListView)
                } else {
                    UiIcon.Symbol(MiuixIcons.Symbol.GridView)
                }
                val desc = stringResource(if (gridView) R.string.settings_eh_list_mode else R.string.settings_eh_list_mode_thumb)
                UiIconRenderer(icon = icon, contentDescription = desc)
            }
            val labelsStr = stringResource(id = R.string.download_labels)
            val startAllStr = stringResource(id = R.string.download_start_all)
            val stopAllStr = stringResource(id = R.string.download_stop_all)
            val resetProgressStr = stringResource(id = R.string.download_reset_reading_progress)
            val resetProgressMsg = stringResource(id = R.string.reset_reading_progress_message)
            val startAllReversedStr = stringResource(id = R.string.download_start_all_reversed)
            val historyStr = stringResource(id = R.string.history)

            val menuEntry = remember(sideSheetState, list) {
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = labelsStr,
                            onClick = { launch { sideSheetState.open() } },
                        ),
                        DropdownItem(
                            text = startAllStr,
                            onClick = { DownloadService.startService(DownloadService.ACTION_START_ALL) },
                        ),
                        DropdownItem(
                            text = stopAllStr,
                            onClick = { launchIO { DownloadManager.stopAllDownload() } },
                        ),
                        DropdownItem(
                            text = resetProgressStr,
                            onClick = {
                                launchIO {
                                    awaitConfirmationOrCancel(
                                        confirmText = android.R.string.ok,
                                        dismissText = android.R.string.cancel,
                                    ) {
                                        Text(text = resetProgressMsg)
                                    }
                                    withNonCancellableContext {
                                        DownloadManager.resetAllReadingProgress()
                                    }
                                }
                            },
                        ),
                        DropdownItem(
                            text = startAllReversedStr,
                            onClick = {
                                val gidList = list.filter { it.state != DownloadInfo.STATE_FINISH }.asReversed().mapToLongArray(DownloadInfo::gid)
                                DownloadService.startRangeDownload(gidList)
                            },
                        ),
                        // 手机端底部栏只有 6 项，历史记录没有入口，这里补一个
                        DropdownItem(
                            text = historyStr,
                            onClick = { navigator.navigate(HistoryScreenDestination) },
                        ),
                    ),
                )
            }
            WindowIconDropdownMenu(entry = menuEntry) {
                MiuixSymbolIcon(symbol = MiuixIcons.Symbol.More, contentDescription = stringResource(R.string.more_actions))
            }
        },
    ) { contentPadding ->
        val height by collectListThumbSizeAsState()
        val marginH = dimensionResource(id = com.hippo.ehviewer.R.dimen.gallery_list_margin_h)
        val realPadding = contentPadding + PaddingValues(marginH, dimensionResource(id = com.hippo.ehviewer.R.dimen.gallery_list_margin_v))
        // 原地旋转时 paddingValues/density 会变化，连接体内惰性读取最新值（remember 无 key 不重建）
        val currentContentPadding by rememberUpdatedState(contentPadding)
        val currentDensity by rememberUpdatedState(density)
        val searchBarConnection = remember {
            val slop = ViewConfiguration.get(contextOf<Context>()).scaledTouchSlop
            object : NestedScrollConnection {
                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    val dy = -consumed.y
                    if (dy >= slop) {
                        fabHidden = true
                    } else if (dy <= -slop / 2) {
                        fabHidden = false
                    }
                    val topPaddingPx = with(currentDensity) { currentContentPadding.calculateTopPadding().roundToPx() }
                    searchBarOffsetY = (searchBarOffsetY - dy).roundToInt().coerceIn(-topPaddingPx, 0)
                    return Offset.Zero // We never consume it
                }
            }
        }

        fun onItemClick(info: DownloadInfo) {
            launchIO { EhDB.putHistoryInfo(info) }
            navToReader(info.galleryInfo)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            // 列宽按网格自身可用宽度算：窗口宽度会把侧边导航栏与外边距也算进去，宽屏下列数偏多
            val availableWidthDp = (maxWidth - marginH * 2).value.roundToInt().coerceAtLeast(1)
            Crossfade(targetState = gridView, label = "Downloads") { showGridView ->
                if (showGridView) {
                    val gridInterval = dimensionResource(com.hippo.ehviewer.R.dimen.gallery_grid_interval)
                    val configuredThumbColumns = collectConfiguredThumbColumns()
                    // 横屏/宽屏下按可用宽度补足列数，避免固定列数把缩略图拉得过宽
                    val thumbColumns = WindowLayout.thumbGridColumns(availableWidthDp, configuredThumbColumns)
                    FastScrollLazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(thumbColumns),
                        modifier = Modifier.nestedScroll(searchBarConnection).fillMaxSize(),
                        contentPadding = realPadding,
                        verticalItemSpacing = gridInterval,
                        horizontalArrangement = Arrangement.spacedBy(gridInterval),
                    ) {
                        items(list, key = { it.gid }) { info ->
                            val checked = info.gid in checkedInfoMap
                            CheckableItem(
                                checked = checked,
                                modifier = Modifier.thenIf(animateItems) { animateItem() },
                            ) { interactionSource ->
                                GalleryInfoGridItem(
                                    onClick = {
                                        if (selectMode) {
                                            if (checked) {
                                                checkedInfoMap.remove(info.gid)
                                            } else {
                                                checkedInfoMap[info.gid] = info
                                            }
                                        } else {
                                            onItemClick(info)
                                        }
                                    },
                                    onLongClick = {
                                        checkedInfoMap[info.gid] = info
                                    },
                                    info = info,
                                    onThumbClick = if (selectMode) {
                                        null
                                    } else {
                                        { navigate(info.galleryInfo.asDst()) }
                                    },
                                    showLanguage = false,
                                    showProgress = showProgress,
                                    interactionSource = interactionSource,
                                )
                            }
                        }
                    }
                } else {
                    val listSpacing = dimensionResource(com.hippo.ehviewer.R.dimen.gallery_list_interval)
                    val configuredColumnWidth by collectDetailSizeAsState()
                    // 宽屏下压最小列宽，保证下载列表至少两列而不是把卡片拉伸成满宽
                    val columnWidth = WindowLayout.detailMinColumnWidth(
                        availableWidthDp = availableWidthDp,
                        configuredMinWidthDp = configuredColumnWidth.value.toInt(),
                        spacingDp = listSpacing.value.roundToInt(),
                    ).dp
                    FastScrollLazyVerticalGrid(
                        columns = GridCells.Adaptive(columnWidth),
                        modifier = Modifier.nestedScroll(searchBarConnection).fillMaxSize(),
                        contentPadding = realPadding,
                        verticalArrangement = Arrangement.spacedBy(listSpacing),
                        horizontalArrangement = Arrangement.spacedBy(listSpacing),
                    ) {
                        items(list, key = { it.gid }) { info ->
                            val checked = info.gid in checkedInfoMap
                            CheckableItem(
                                checked = checked,
                                modifier = Modifier.thenIf(animateItems) { animateItem() },
                            ) { interactionSource ->
                                DownloadCard(
                                    onClick = {
                                        if (selectMode) {
                                            if (checked) {
                                                checkedInfoMap.remove(info.gid)
                                            } else {
                                                checkedInfoMap[info.gid] = info
                                            }
                                        } else {
                                            onItemClick(info)
                                        }
                                    },
                                    onThumbClick = {
                                        navigate(info.galleryInfo.asDst())
                                    },
                                    onLongClick = {
                                        checkedInfoMap[info.gid] = info
                                    },
                                    onStart = {
                                        DownloadService.startDownload(info.galleryInfo)
                                    },
                                    onStop = { launchIO { DownloadManager.stopDownload(info.gid) } },
                                    info = info,
                                    selectMode = selectMode,
                                    showProgress = showProgress,
                                    modifier = Modifier.height(height),
                                    interactionSource = interactionSource,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                InfiniteProgressIndicator()
            }
        } else if (list.isEmpty()) {
            Column(
                modifier = Modifier.padding(realPadding).fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = EhIcons.Big.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.padding(16.dp).size(120.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                Text(
                    text = stringResource(id = R.string.no_download_info),
                    style = MiuixTheme.textStyles.title2,
                )
            }
        }
    }

    val hideFab by asyncState(
        produce = { fabHidden },
        transform = {
            onEachLatest { hide ->
                if (!hide) delay(FAB_ANIMATE_TIME.toLong())
            }
        },
    )

    FabLayout(
        hidden = hideFab && !selectMode,
        expanded = fabExpanded || selectMode,
        onExpandChanged = {
            fabExpanded = it
            checkedInfoMap.clear()
        },
        autoCancel = !selectMode,
    ) {
        if (!selectMode) {
            onClick(EhIcons.Default.Shuffle) {
                if (list.isNotEmpty()) {
                    withUIContext { navToReader(list.random().galleryInfo) }
                }
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.Sort1)) {
                val oldMode = SortMode.from(sortMode)
                val sortModes = contextOf<Context>().resources.getStringArray(com.hippo.ehviewer.R.array.download_sort_modes).toList()
                val (selected, checked) = awaitSelectItemWithCheckBox(
                    sortModes,
                    R.string.sort_by,
                    R.string.group_by_download_label,
                    SortMode.All.indexOfFirst { it.field == oldMode.field && it.order == oldMode.order },
                    oldMode.groupByDownloadLabel,
                )
                val mode = SortMode.All[selected].copy(groupByDownloadLabel = checked)
                if (mode != oldMode) {
                    sortMode = mode.flag
                    isLoading = true
                    DownloadManager.sortDownloads(mode)
                    invalidateKey = !invalidateKey
                }
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.Filter)) {
                val downloadStates = contextOf<Context>().resources.getStringArray(com.hippo.ehviewer.R.array.download_state).toList()
                val state = awaitSingleChoice(
                    downloadStates,
                    filterState.state + 1,
                    R.string.download_filter,
                ) - 1
                filterState = filterState.copy(state = state)
            }
        } else {
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.SelectAll), autoClose = false) {
                val info = list.associateBy { it.gid }
                checkedInfoMap.putAll(info)
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.Play)) {
                val gidList = checkedInfoMap.takeAndClear().mapToLongArray(DownloadInfo::gid)
                DownloadService.startRangeDownload(gidList)
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.Pause)) {
                val gidList = checkedInfoMap.takeAndClear().mapToLongArray(DownloadInfo::gid)
                DownloadManager.stopRangeDownload(gidList)
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.Delete)) {
                val infoList = checkedInfoMap.takeAndClear()
                confirmRemoveDownloadRange(infoList)
                list.removeAll(infoList)
            }
            onClick(UiIcon.Symbol(MiuixIcons.Symbol.MoveFile)) {
                val infoList = checkedInfoMap.takeAndClear()
                val toLabel = showMoveDownloadLabelList(infoList)
                with(filterState) {
                    if (label != "" && label != toLabel) {
                        list.removeAll(infoList)
                    }
                }
            }
        }
    }
}

private const val LABEL_PREFIX = "label:"
