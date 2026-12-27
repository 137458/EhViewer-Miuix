package com.hippo.ehviewer.ui.update

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ehviewer.core.i18n.R
import com.ehviewer.core.ui.component.BlurredBar
import com.ehviewer.core.ui.component.blurBackdropSource
import com.ehviewer.core.ui.component.rememberBlurBackdrop
import com.ehviewer.core.ui.component.rememberEhSquircleShape
import com.ehviewer.core.ui.effect.BgEffectBackground
import com.ehviewer.core.ui.effect.isRuntimeShaderSupported
import com.ehviewer.core.ui.util.LocalBottomBarContentPadding
import com.ehviewer.core.ui.util.LocalWindowLayout
import com.ehviewer.core.ui.util.readableWidth
import com.ehviewer.core.util.launch
import com.hippo.ehviewer.BuildConfig
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.asMutableState
import com.hippo.ehviewer.ui.Screen
import com.hippo.ehviewer.ui.component.MarkdownText
import com.hippo.ehviewer.ui.component.rememberAppIconBitmap
import com.hippo.ehviewer.ui.main.NavigationIcon
import com.hippo.ehviewer.ui.openBrowser
import com.hippo.ehviewer.ui.settings.Preference
import com.hippo.ehviewer.ui.settings.SimpleMenuPreferenceInt
import com.hippo.ehviewer.ui.settings.SwitchPreference
import com.hippo.ehviewer.updater.AppUpdater
import com.hippo.ehviewer.updater.Release
import com.hippo.ehviewer.util.AppConfig
import com.hippo.ehviewer.util.displayString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.tarsin.coroutines.runSuspendCatching
import moe.tarsin.snackbar
import moe.tarsin.string
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarResult
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val REPO_URL = "https://github.com/${BuildConfig.REPO_NAME}"
private const val RELEASES_URL = "$REPO_URL/releases"
private const val ACTIONS_URL = "$REPO_URL/actions"

/**
 * 官方 Miuix / HyperOS 视觉规范系统与应用更新页。
 * 遵循 Xiaomi HyperOS 规范 Hero 滚动视差层级架构与卡片系统。
 */
@Destination<RootGraph>
@Composable
fun AnimatedVisibilityScope.UpdateScreen(navigator: DestinationsNavigator) = Screen(navigator) {
    val topAppBarScrollBehavior = MiuixScrollBehavior()
    val lazyListState = rememberLazyListState()
    val context = LocalContext.current
    val backdrop = rememberBlurBackdrop()

    val appIcon = rememberAppIconBitmap()

    fun launchSnackbar(message: String) = launch { snackbar(message) }

    var isChecking by remember { mutableStateOf(false) }
    var updateRelease by remember { mutableStateOf<Release?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var dialogRelease by remember { mutableStateOf<Release?>(null) }

    fun performCheck(userInitiated: Boolean = false, forceCheck: Boolean = userInitiated) {
        if (isChecking) return
        isChecking = true
        launch {
            runSuspendCatching {
                withContext(Dispatchers.IO) {
                    AppUpdater.checkForUpdate(forceCheck = forceCheck, returnLatestIfNoUpdate = true)
                }
            }.onSuccess { release ->
                isChecking = false
                updateRelease = release
                if (release != null && release.hasUpdate) {
                    val ignored = Settings.ignoredUpdateVersion.value
                    if (
                        shouldPromptUpdate(
                            version = release.version,
                            ignoredVersion = ignored,
                            promptedVersion = UpdatePromptTracker.promptedVersion,
                            userInitiated = userInitiated,
                        )
                    ) {
                        UpdatePromptTracker.markPrompted(release.version)
                        dialogRelease = release
                        showDialog = true
                    }
                } else if (userInitiated) {
                    launchSnackbar(string(R.string.already_latest_version))
                }
            }.onFailure { e ->
                isChecking = false
                if (userInitiated) {
                    launchSnackbar(string(R.string.update_failed, e.displayString()))
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        performCheck(userInitiated = false, forceCheck = true)
    }

    val scrollProgress by remember {
        derivedStateOf {
            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> {
                    val spacer = lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == "logoSpacer" }
                    if (spacer != null && spacer.size > 0) {
                        (lazyListState.firstVisibleItemScrollOffset.toFloat() / spacer.size).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                }
            }
        }
    }

    val density = LocalDensity.current
    var logoHeightDp by remember { mutableStateOf(200.dp) }
    val colorScheme = MiuixTheme.colorScheme
    val windowLayout = LocalWindowLayout.current
    val isLandscape = windowLayout.isLandscape

    Scaffold(
        topBar = {
            val barColor = if (backdrop != null) {
                Color.Transparent
            } else if (scrollProgress == 1f) {
                colorScheme.surface
            } else {
                Color.Transparent
            }
            val titleColor = colorScheme.onSurface.copy(
                alpha = ((scrollProgress - 0.35f) / 0.65f).coerceIn(0f, 1f),
            )
            BlurredBar(
                backdrop = backdrop,
                scrollBehavior = topAppBarScrollBehavior,
            ) {
                SmallTopAppBar(
                    title = stringResource(R.string.update_screen_title),
                    scrollBehavior = topAppBarScrollBehavior,
                    color = barColor,
                    titleColor = titleColor,
                    navigationIcon = { NavigationIcon() },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blurBackdropSource(backdrop),
            contentAlignment = Alignment.TopCenter,
        ) {
            BgEffectBackground(
                dynamicBackground = isRuntimeShaderSupported(),
                isOs3Effect = true,
                isFullSize = true,
                modifier = Modifier.fillMaxSize(),
                alpha = { 1f - scrollProgress },
            ) {
                // ── 顶部官方规范 Hero 视觉 ──
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                top = innerPadding.calculateTopPadding() + 8.dp,
                                start = 24.dp,
                                end = 24.dp,
                            )
                            .onSizeChanged { size ->
                                with(density) { logoHeightDp = size.height.toDp() }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        UpdateHeroIcon(compact = true, appIcon = appIcon, scrollProgress = scrollProgress)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.graphicsLayer {
                                val nameProgress = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
                                alpha = 1 - nameProgress
                                scaleX = 1 - (nameProgress * 0.05f)
                                scaleY = 1 - (nameProgress * 0.05f)
                            },
                        ) {
                            UpdateHeroTitle(compact = true, scrollProgress = scrollProgress)
                            Spacer(modifier = Modifier.height(2.dp))
                            UpdateHeroStatus(
                                compact = true,
                                isChecking = isChecking,
                                updateRelease = updateRelease,
                                scrollProgress = scrollProgress,
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = innerPadding.calculateTopPadding() + 24.dp)
                            .onSizeChanged { size ->
                                with(density) { logoHeightDp = size.height.toDp() }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        UpdateHeroIcon(compact = false, appIcon = appIcon, scrollProgress = scrollProgress)
                        Spacer(modifier = Modifier.height(16.dp))
                        UpdateHeroTitle(compact = false, scrollProgress = scrollProgress)
                        Spacer(modifier = Modifier.height(6.dp))
                        UpdateHeroStatus(
                            compact = false,
                            isChecking = isChecking,
                            updateRelease = updateRelease,
                            scrollProgress = scrollProgress,
                        )
                    }
                }

                // ── 滚动内容列表 ──
                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .readableWidth()
                        .nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        top = innerPadding.calculateTopPadding(),
                        bottom = innerPadding.calculateBottomPadding() + 24.dp,
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item(key = "logoSpacer") {
                        // 占位要补齐 Hero 悬浮层的实际排版高度：横屏紧凑 Row 比竖屏 Column 矮，
                        // 差值随本页 Hero 尺寸变化，不是设备断点，故保留页内取值。
                        val spacerExtra = if (isLandscape) 12.dp else 48.dp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(logoHeightDp + spacerExtra),
                        )
                    }

                    // ── 更新日志卡片（无论是否有新版本均展示更新日志） ──
                    if (updateRelease != null) {
                        val rel = updateRelease!!
                        item(key = "changelog") {
                            val cardTitle = if (rel.hasUpdate) {
                                stringResource(R.string.update_changelog_title_new, rel.version)
                            } else {
                                stringResource(R.string.update_changelog_title_current, rel.version)
                            }
                            SmallTitle(text = cardTitle)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = rel.releaseTitle.ifBlank { stringResource(R.string.update_release_default_title) },
                                        style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Bold),
                                        color = colorScheme.onSurface,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    MarkdownText(
                                        markdown = rel.changelog,
                                        modifier = Modifier.fillMaxWidth(),
                                        baseFontSize = 14,
                                    )
                                    if (rel.hasUpdate) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        TextButton(
                                            text = stringResource(R.string.update_btn_download_now),
                                            onClick = {
                                                dialogRelease = rel
                                                showDialog = true
                                            },
                                            colors = ButtonDefaults.textButtonColorsPrimary(),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // ── 更新设置 ──
                    item(key = "settings") {
                        SmallTitle(text = stringResource(R.string.update_section_settings))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            SwitchPreference(
                                title = stringResource(id = R.string.backup_before_update),
                                state = Settings.backupBeforeUpdate.asMutableState(),
                            )
                            SwitchPreference(
                                title = stringResource(id = R.string.use_ci_update_channel),
                                state = Settings.useCIUpdateChannel.asMutableState(),
                            )
                            SimpleMenuPreferenceInt(
                                title = stringResource(id = R.string.auto_updates),
                                entry = com.hippo.ehviewer.R.array.update_frequency,
                                entryValueRes = com.hippo.ehviewer.R.array.update_frequency_values,
                                state = Settings.updateIntervalDays.asMutableState(),
                            )
                            val ignored = Settings.ignoredUpdateVersion.value
                            if (ignored != null) {
                                // 回调期文案组合期提升，规避 LocalContextGetResourceValueCall
                                val restoreAlertText = stringResource(R.string.update_msg_restore_alert, ignored)
                                Preference(
                                    title = stringResource(R.string.update_pref_ignore_title),
                                    summary = stringResource(R.string.update_pref_ignore_ignored, ignored) + stringResource(R.string.update_pref_restore_summary),
                                    onClick = {
                                        Settings.ignoredUpdateVersion.value = null
                                        // 恢复提醒时同时解除提示压制，否则同版本仍不会再提示。
                                        UpdatePromptTracker.forget(ignored)
                                        launchSnackbar(restoreAlertText)
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // ── 版本通道与操作 ──
                    item(key = "channel") {
                        SmallTitle(text = stringResource(R.string.update_section_channel))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            BasicComponent(
                                title = stringResource(R.string.update_pref_manual_check_title),
                                summary = if (isChecking) {
                                    stringResource(R.string.update_pref_manual_check_busy)
                                } else {
                                    stringResource(R.string.update_pref_manual_check_idle)
                                },
                                onClick = { performCheck(userInitiated = true) },
                                endActions = {
                                    if (isChecking) {
                                        InfiniteProgressIndicator(modifier = Modifier.size(16.dp))
                                    }
                                },
                            )
                            BasicComponent(
                                title = stringResource(R.string.update_pref_github_releases),
                                summary = stringResource(R.string.update_pref_github_releases_summary),
                                onClick = { with(context) { openBrowser(RELEASES_URL) } },
                            )
                            BasicComponent(
                                title = stringResource(R.string.update_pref_github_ci),
                                summary = stringResource(R.string.update_pref_github_ci_summary),
                                onClick = { with(context) { openBrowser(ACTIONS_URL) } },
                            )
                            BasicComponent(
                                title = stringResource(R.string.settings_about_source),
                                summary = REPO_URL,
                                onClick = { with(context) { openBrowser(REPO_URL) } },
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    // ── 构建与版本详情 ──
                    item(key = "build_info") {
                        SmallTitle(text = stringResource(R.string.settings_about_version))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                        ) {
                            Preference(
                                title = stringResource(R.string.update_build_version_name),
                                summary = "${BuildConfig.VERSION_NAME} (${BuildConfig.RAW_VERSION_NAME})",
                            )
                            Preference(
                                title = stringResource(R.string.update_build_commit_sha),
                                summary = BuildConfig.COMMIT_SHA,
                            )
                            Preference(
                                title = stringResource(R.string.update_build_time),
                                summary = AppConfig.commitTime,
                            )
                        }
                    }

                    item(key = "bottomPadding") {
                        Spacer(modifier = Modifier.height(LocalBottomBarContentPadding.current + 24.dp))
                    }
                }
            }
        }

        // ── 保持现有效果的更新弹窗 ──
        if (showDialog && dialogRelease != null) {
            val currentRelease = dialogRelease!!
            // onIgnore 的 version 恒为当前弹窗 release.version，文案可组合期提升
            val ignoreAlertText = stringResource(R.string.update_msg_ignore_alert, currentRelease.version)
            val undoText = stringResource(R.string.update_msg_undo_ignore)
            UpdateDialog(
                show = showDialog,
                release = currentRelease,
                onDismiss = { showDialog = false },
                onIgnore = { ver ->
                    val previous = Settings.ignoredUpdateVersion.value
                    Settings.ignoredUpdateVersion.value = ver
                    showDialog = false
                    launch {
                        val result = snackbar(ignoreAlertText, undoText, true)
                        if (result == SnackbarResult.ActionPerformed) {
                            Settings.ignoredUpdateVersion.value = previous
                            UpdatePromptTracker.forget(ver)
                        }
                    }
                },
            )
        }
    }
}

/** Hero 图标：横屏（compact）用小尺寸与更小的圆角。 */
@Composable
private fun UpdateHeroIcon(compact: Boolean, appIcon: ImageBitmap?, scrollProgress: Float) {
    val iconShape = rememberEhSquircleShape(if (compact) 16.dp else 24.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(if (compact) 56.dp else 88.dp)
            .graphicsLayer {
                val iconProgress = ((scrollProgress - 0.35f) / 0.15f).coerceIn(0f, 1f)
                clip = true
                shape = iconShape
                alpha = 1 - iconProgress
                scaleX = 1 - (iconProgress * 0.05f)
                scaleY = 1 - (iconProgress * 0.05f)
            }
            .background(MiuixTheme.colorScheme.surfaceContainer),
    ) {
        if (appIcon != null) {
            Image(
                bitmap = appIcon,
                contentDescription = "EhViewer",
                modifier = Modifier.size(if (compact) 36.dp else 56.dp),
            )
        }
    }
}

/** Hero 标题：随滚动进度淡出并轻微收缩。 */
@Composable
private fun UpdateHeroTitle(compact: Boolean, scrollProgress: Float) {
    Text(
        text = "EhViewer",
        style = if (compact) {
            MiuixTheme.textStyles.title3.copy(fontWeight = FontWeight.Bold)
        } else {
            MiuixTheme.textStyles.title2.copy(fontWeight = FontWeight.Bold)
        },
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.graphicsLayer {
            val nameProgress = ((scrollProgress - 0.20f) / 0.15f).coerceIn(0f, 1f)
            alpha = 1 - nameProgress
            scaleX = 1 - (nameProgress * 0.05f)
            scaleY = 1 - (nameProgress * 0.05f)
        },
    )
}

/**
 * Hero 版本状态行。
 *
 * 竖屏需要撑满宽度居中，并单独按滚动进度淡出；横屏由父 Column 统一淡出，因此不叠加。
 */
@Composable
private fun UpdateHeroStatus(
    compact: Boolean,
    isChecking: Boolean,
    updateRelease: Release?,
    scrollProgress: Float,
) {
    val colorScheme = MiuixTheme.colorScheme
    val fontSize = if (compact) 12.sp else 14.sp
    val textAlign = if (compact) null else TextAlign.Center
    val modifier = if (compact) {
        Modifier
    } else {
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val verProgress = ((scrollProgress - 0.05f) / 0.15f).coerceIn(0f, 1f)
                alpha = 1 - verProgress
            }
    }
    when {
        isChecking -> Text(
            text = stringResource(R.string.update_checking_hint),
            color = colorScheme.onSurfaceVariantSummary,
            fontSize = fontSize,
            textAlign = textAlign,
            modifier = modifier,
        )
        updateRelease != null && updateRelease.hasUpdate -> Text(
            text = stringResource(R.string.update_found_header, updateRelease.version, BuildConfig.RAW_VERSION_NAME),
            color = colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = fontSize,
            textAlign = textAlign,
            modifier = modifier,
        )
        else -> Text(
            text = stringResource(R.string.update_latest_header, BuildConfig.RAW_VERSION_NAME),
            color = colorScheme.onSurfaceVariantSummary,
            fontSize = fontSize,
            textAlign = textAlign,
            modifier = modifier,
        )
    }
}
