package com.hippo.ehviewer.ui.main

import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.ehviewer.core.model.GalleryInfo
import com.ehviewer.core.model.GalleryInfo.Companion.NOT_FAVORITED
import com.ehviewer.core.ui.component.CrystalCard
import com.ehviewer.core.ui.component.GalleryListCardRating
import com.ehviewer.core.ui.component.MiuixSymbolIcon
import com.ehviewer.core.ui.component.rememberEhSquircleShape
import com.ehviewer.core.ui.util.SharedElementBox
import com.ehviewer.core.ui.util.TransitionsVisibilityScope
import com.ehviewer.core.ui.util.listThumbGenerator
import com.hippo.ehviewer.EhDB
import com.hippo.ehviewer.client.EhUtils
import com.hippo.ehviewer.download.DownloadManager
import com.hippo.ehviewer.util.FavouriteStatusRouter
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Download
import top.yukonga.miuix.kmp.icon.symbol.FavoritesFill
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
context(_: SharedTransitionScope, _: TransitionsVisibilityScope)
fun GalleryInfoListItem(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    info: GalleryInfo,
    showPages: Boolean,
    showProgress: Boolean,
    modifier: Modifier = Modifier,
    isInFavScene: Boolean = false,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) = CrystalCard(
    modifier = modifier,
    onClick = onClick,
    onLongClick = onLongClick,
    interactionSource = interactionSource,
) {
    Row {
        with(listThumbGenerator) {
            EhThumbCard(
                key = info,
                modifier = Modifier.aspectRatio(DEFAULT_RATIO),
            )
        }
        Column(modifier = Modifier.padding(start = 8.dp, top = 2.dp, end = 4.dp, bottom = 4.dp)) {
            Text(
                text = EhUtils.getSuitableTitle(info),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MiuixTheme.textStyles.body1,
            )
            Spacer(modifier = Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = info.uploader.orEmpty(),
                    modifier = Modifier.alignByBaseline().alpha(if (info.disowned) 0.5f else 1f),
                    style = MiuixTheme.textStyles.footnote1,
                )
                Spacer(modifier = Modifier.weight(1f))
                if (isInFavScene) {
                    info.favoriteNote?.let {
                        Text(
                            text = it,
                            modifier = Modifier.alignByBaseline(),
                            fontStyle = FontStyle.Italic,
                            style = MiuixTheme.textStyles.footnote1,
                        )
                    }
                } else {
                    val showFav by FavouriteStatusRouter.collectAsState(info) { it != NOT_FAVORITED }
                    if (showFav) {
                        MiuixSymbolIcon(
                            symbol = MiuixIcons.Symbol.FavoritesFill,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp).align(Alignment.CenterVertically),
                            tint = EhUtils.favoriteIconColor,
                        )
                        info.favoriteName?.let {
                            Text(
                                text = it,
                                modifier = Modifier.alignByBaseline(),
                                style = MiuixTheme.textStyles.footnote1,
                            )
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Place the rating near the uploader text as there's more visual space
                GalleryListCardRating(rating = info.rating, modifier = Modifier.padding(top = 1.dp, bottom = 3.dp))
                Spacer(modifier = Modifier.weight(1f))
                val downloaded by DownloadManager.collectContainDownloadInfo(info.gid)
                if (downloaded) {
                    MiuixSymbolIcon(
                        symbol = MiuixIcons.Symbol.Download,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MiuixTheme.colorScheme.primary,
                    )
                }
                info.simpleLanguage?.let {
                    Text(text = it, style = MiuixTheme.textStyles.footnote1)
                }
                if (info.pages != 0 && showPages) {
                    val readProgress = if (showProgress) {
                        remember(info.gid) { EhDB.getReadProgressFlow(info.gid) }.collectAsStateWithLifecycle(0).value
                    } else {
                        0
                    }
                    Text(
                        text = if (readProgress > 0) "${readProgress + 1}/${info.pages}P" else "${info.pages}P",
                        style = MiuixTheme.textStyles.footnote1,
                    )
                }
            }
            Row(
                modifier = Modifier.widthIn(max = 1000.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val categoryColor = EhUtils.getCategoryColor(info.category)
                val categoryText = EhUtils.getCategory(info.category).uppercase()
                Text(
                    text = categoryText,
                    modifier = Modifier
                        .squircleClip(6.dp)
                        .background(categoryColor)
                        .padding(vertical = 2.dp, horizontal = 6.dp),
                    color = EhUtils.getCategoryTextColor(categoryColor),
                    style = MiuixTheme.textStyles.footnote2,
                )
                val displayTags = remember(info.simpleTags) {
                    info.simpleTags?.filterNot { it.startsWith("language:") }?.take(2)
                }
                if (!displayTags.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    displayTags.forEach { rawTag ->
                        val tagText = rawTag.substringAfter(':')
                        Text(
                            text = tagText,
                            modifier = Modifier
                                .squircleClip(4.dp)
                                .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f))
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            style = MiuixTheme.textStyles.footnote2,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = info.posted.orEmpty(),
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                )
            }
        }
    }
}

@Composable
context(_: SharedTransitionScope, _: TransitionsVisibilityScope)
fun GalleryInfoGridItem(
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    info: GalleryInfo,
    modifier: Modifier = Modifier,
    onThumbClick: (() -> Unit)? = null,
    showLanguage: Boolean = true,
    showPages: Boolean = true,
    showProgress: Boolean = true,
    showFavoriteStatus: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) = CrystalCard(
    modifier = modifier,
    onClick = onClick,
    onLongClick = onLongClick,
    interactionSource = interactionSource,
) {
    Box(
        modifier = if (onThumbClick != null) {
            Modifier.clickable(onClick = onThumbClick)
        } else {
            Modifier
        },
    ) {
        with(listThumbGenerator) {
            SharedElementBox(key = "${info.gid}", shape = rememberEhSquircleShape(12.dp)) {
                var ratio by remember(info) {
                    val ratio = if (info.thumbHeight != 0) {
                        (info.thumbWidth.toFloat() / info.thumbHeight).coerceIn(MIN_RATIO, MAX_RATIO)
                    } else {
                        DEFAULT_RATIO
                    }
                    mutableFloatStateOf(ratio)
                }
                AsyncImage(
                    model = requestOf(info),
                    contentDescription = null,
                    modifier = Modifier.aspectRatio(ratio),
                    onSuccess = {
                        ratio = (it.result.image.width.toFloat() / it.result.image.height).coerceIn(MIN_RATIO, MAX_RATIO)
                    },
                )
            }
        }
        val categoryColor = EhUtils.getCategoryColor(info.category)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .squircleClip(6.dp)
                .background(categoryColor)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val shouldShowLanguage = showLanguage && info.simpleLanguage != null
            val textColor = EhUtils.getCategoryTextColor(categoryColor)
            if (showPages && info.pages > 0) {
                val readProgress = if (showProgress) {
                    remember(info.gid) { EhDB.getReadProgressFlow(info.gid) }.collectAsStateWithLifecycle(0).value
                } else {
                    0
                }
                Text(
                    text = if (readProgress > 0) "${readProgress + 1}/${info.pages}" else "${info.pages}",
                    style = MiuixTheme.textStyles.footnote2,
                    color = textColor,
                )
                if (shouldShowLanguage) {
                    Spacer(modifier = Modifier.width(4.dp))
                }
            }
            if (shouldShowLanguage) {
                Text(
                    text = info.simpleLanguage.orEmpty(),
                    style = MiuixTheme.textStyles.footnote2,
                    color = textColor,
                )
            }
        }
        if (showFavoriteStatus) {
            val isFavorited by FavouriteStatusRouter.collectAsState(info) { it != NOT_FAVORITED }
            if (isFavorited) {
                MiuixSymbolIcon(
                    symbol = MiuixIcons.Symbol.FavoritesFill,
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                    tint = EhUtils.favoriteIconColor,
                )
            }
        }
    }
}

private const val MIN_RATIO = 0.5F
private const val MAX_RATIO = 1.5F
const val DEFAULT_RATIO = 0.67F
