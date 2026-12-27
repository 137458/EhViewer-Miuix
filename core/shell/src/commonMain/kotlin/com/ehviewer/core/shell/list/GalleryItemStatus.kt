package com.ehviewer.core.shell.list

// 画廊条目的状态由宿主提供；共享组件不感知收藏、下载与阅读进度的数据源。
data class GalleryItemStatus(
    val isFavorited: Boolean = false,
    val favoriteName: String? = null,
    val favoriteNote: String? = null,
    val isDownloaded: Boolean = false,
    val readProgress: Int = 0,
    val harmonizeColor: Boolean = true,
    val isInFavScene: Boolean = false,
) {
    companion object {
        val Empty = GalleryItemStatus()
    }
}
