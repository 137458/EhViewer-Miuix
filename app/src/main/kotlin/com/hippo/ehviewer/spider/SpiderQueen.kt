/*
 * Copyright 2016 Hippo Seven
 * Rewrite with Kotlin coroutines, Tarsin Norbin 2023
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.hippo.ehviewer.spider

import androidx.annotation.IntDef
import arrow.core.Either
import arrow.core.getOrElse
import arrow.core.partially1
import com.ehviewer.core.files.find
import com.ehviewer.core.i18n.R
import com.ehviewer.core.model.GalleryInfo
import com.ehviewer.core.model.GalleryPreview
import com.ehviewer.core.util.logcat
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.client.EhEngine
import com.hippo.ehviewer.client.EhUrl
import com.hippo.ehviewer.client.EhUrl.getGalleryDetailUrl
import com.hippo.ehviewer.client.EhUrl.referer
import com.hippo.ehviewer.client.EhUtils
import com.hippo.ehviewer.client.exception.FatalException
import com.hippo.ehviewer.client.exception.QuotaExceededException
import com.hippo.ehviewer.util.displayString
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.decrementAndFetch
import kotlin.concurrent.atomics.incrementAndFetch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import moe.tarsin.coroutines.runSuspendCatching
import okio.FileNotFoundException
import okio.Path
import splitties.init.appCtx

class SpiderQueen private constructor(val galleryInfo: GalleryInfo) : CoroutineScope {
    override val coroutineContext = Dispatchers.IO + SupervisorJob()

    @Volatile
    lateinit var pageStates: IntArray
    lateinit var spiderInfo: SpiderInfo

    val spiderDen: SpiderDen = SpiderDen(galleryInfo)
    private val mPageStateLock = Any()
    private val mDownloadedPages = AtomicInt(0)
    private val mFinishedPages = AtomicInt(0)
    private val mModeState = SpiderModeState()

    private enum class Completion {
        NONE,
        ALL_FINISHED,
        ALL_FAILED,
    }
    private val mSpiderListeners: MutableList<OnSpiderListener> = ArrayList()

    private var mReadReference = 0
    private var mDownloadReference = 0

    fun addOnSpiderListener(listener: OnSpiderListener) {
        synchronized(mSpiderListeners) { mSpiderListeners.add(listener) }
    }

    fun removeOnSpiderListener(listener: OnSpiderListener) {
        synchronized(mSpiderListeners) { mSpiderListeners.remove(listener) }
    }

    private fun notifyGetPages(pages: Int) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach { it.onGetPages(pages) }
        }
    }

    fun notifyFatal(error: FatalException) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach { it.onFatal(error) }
        }
    }

    fun notifyPageDownload(index: Int, contentLength: Long, receivedSize: Long, bytesRead: Int) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach {
                it.onPageDownload(
                    index,
                    contentLength,
                    receivedSize,
                    bytesRead,
                )
            }
        }
    }

    private fun notifyPageSuccess(index: Int) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach {
                it.onPageSuccess(
                    index,
                    mFinishedPages.load(),
                    mDownloadedPages.load(),
                    pageStates.size,
                )
            }
        }
    }

    private fun notifyPageFailure(index: Int, error: String?) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach {
                it.onPageFailure(
                    index,
                    error,
                    mFinishedPages.load(),
                    mDownloadedPages.load(),
                    pageStates.size,
                )
            }
        }
    }

    private fun notifyAllPageDownloaded(failed: Boolean) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach {
                it.onFinish(
                    mFinishedPages.load(),
                    mDownloadedPages.load(),
                    pageStates.size,
                    failed,
                )
            }
        }
    }

    private fun notifyPageReady(index: Int) {
        synchronized(mSpiderListeners) {
            mSpiderListeners.forEach {
                it.onPageReady(index)
            }
        }
    }

    private val isReady
        get() = this::spiderInfo.isInitialized && this::pageStates.isInitialized

    private val updateLock = Mutex()

    private suspend fun updateMode() = runSuspendCatching {
        awaitReady()
        updateLock.withLock {
            val mode: Int = if (mDownloadReference > 0) {
                MODE_DOWNLOAD
            } else {
                MODE_READ
            }
            // Update download page
            val intoDownloadMode = mode == MODE_DOWNLOAD
            if (!intoDownloadMode && mWorkerScope.isDownloadMode) {
                mModeState.exitDownloadMode { spiderDen.setMode(mode) }
            } else {
                spiderDen.setMode(mode)
            }
            if (intoDownloadMode && !mWorkerScope.isDownloadMode) {
                // Clear download state
                synchronized(mPageStateLock) {
                    val temp: IntArray = pageStates
                    var i = 0
                    val n = temp.size
                    while (i < n) {
                        val oldState = temp[i]
                        if (STATE_DOWNLOADING != oldState) {
                            temp[i] = STATE_NONE
                        }
                        i++
                    }
                    mDownloadedPages.store(0)
                    mFinishedPages.store(0)
                }
                mModeState.enterDownloadMode {
                    mWorkerScope.updateRAList((0 until size).toList(), allowDownloadMode = true)
                }
            }
        }
    }

    private fun setMode(@Mode mode: Int) {
        when (mode) {
            MODE_READ -> mReadReference++
            MODE_DOWNLOAD -> mDownloadReference++
        }
        check(mDownloadReference <= 1) { "mDownloadReference can't more than 1" }
    }

    private fun clearMode(@Mode mode: Int) {
        when (mode) {
            MODE_READ -> mReadReference--
            MODE_DOWNLOAD -> mDownloadReference--
        }
        check(!(mReadReference < 0 || mDownloadReference < 0)) { "Mode reference < 0" }
    }

    private val prepareScope = CoroutineScope(coroutineContext + SupervisorJob(coroutineContext.job))
    private val prepareJob = prepareScope.async { doPrepare() }
    private val archiveJob = launch(start = CoroutineStart.LAZY) {
        val failed = spiderDen.archive()
        notifyAllPageDownloaded(failed)
    }

    private suspend fun doPrepare() {
        spiderDen.initDownloadDirIfExist()
        try {
            spiderInfo = readSpiderInfoFromLocal() ?: readSpiderInfoFromInternet()
        } catch (t: Throwable) {
            // 取消不是失败，不能被当成普通错误吞掉
            if (t is CancellationException) throw t
            logcat(t)
            if (galleryInfo.pages > 0) {
                spiderInfo = SpiderInfo(galleryInfo.gid, galleryInfo.token, galleryInfo.pages)
            } else {
                notifyGetPages(0)
                throw t
            }
        }
        val pages = spiderInfo.pages
        check(pages > 0) { "Gallery pages must be positive: $pages" }
        pageStates = IntArray(pages)
        notifyGetPages(pages)
    }

    suspend fun awaitReady() = prepareJob.await()

    private fun stop() {
        val queenScope = this
        launch {
            if (archiveJob.isActive) {
                archiveJob.join()
            }
            if (!spiderDen.postArchive()) {
                if (mWorkerScope.isDownloadMode) {
                    runSuspendCatching {
                        spiderDen.writeComicInfo()
                    }.onFailure {
                        logcat(it)
                    }
                }
                runSuspendCatching {
                    writeSpiderInfoToLocal()
                }.onFailure {
                    logcat(it)
                }
            }
            queenScope.cancel()
        }
    }

    val size
        get() = pageStates.size

    val error: String?
        get() = null

    private fun getPageState(index: Int): Int {
        synchronized(mPageStateLock) {
            return if (index >= 0 && index < pageStates.size) {
                pageStates[index]
            } else {
                STATE_NONE
            }
        }
    }

    fun preloadPages(pages: List<Int>, pair: IntRange) {
        mWorkerScope.updateRAList(pages, pair)
    }

    fun request(index: Int, force: Boolean, orgImg: Boolean = false) {
        // Get page state
        val state = getPageState(index)

        // Fix state for force
        if (force && state == STATE_FINISHED || state == STATE_FAILED) {
            // Update state to none at once
            updatePageState(index, STATE_NONE)
        }
        mWorkerScope.launch(index, force, orgImg)
    }

    fun save(index: Int, file: Path): Boolean {
        val state = getPageState(index)
        return if (STATE_FINISHED != state) {
            false
        } else {
            spiderDen.saveToPath(index, file)
        }
    }

    fun getExtension(index: Int): String? {
        val state = getPageState(index)
        return if (STATE_FINISHED != state) {
            null
        } else {
            spiderDen.getExtension(index)
        }
    }

    private fun readSpiderInfoFromLocal(): SpiderInfo? = spiderDen.downloadDir?.run {
        find(SPIDER_INFO_FILENAME)?.let { file ->
            readCompatFromPath(file)?.takeIf {
                it.gid == galleryInfo.gid && it.token == galleryInfo.token
            }
        }
    }
        ?: readFromCache(galleryInfo.gid)?.takeIf { it.gid == galleryInfo.gid && it.token == galleryInfo.token }

    private fun readPreviews(previews: List<GalleryPreview>, index: Int, spiderInfo: SpiderInfo) {
        if (index == 0) {
            spiderInfo.previewPerPage = previews.size
        } else {
            // 预览列表可能为空（被限流或接口变更），不能直接取 [0]
            previews.firstOrNull()?.let { spiderInfo.previewPerPage = it.position / index }
        }
        previews.forEach {
            if (it.pToken.isNotEmpty()) {
                spiderInfo.pTokenMap[it.position] = it.pToken
            }
        }
    }

    private suspend fun readSpiderInfoFromInternet() = EhEngine.getPreviewList(
        getGalleryDetailUrl(galleryInfo.gid, galleryInfo.token),
    ).run {
        val spiderInfo = SpiderInfo(galleryInfo.gid, galleryInfo.token, total)
        readPreviews(previews, 0, spiderInfo)
        spiderInfo
    }

    private val isMpvAvailable = EhUtils.isMpvAvailable

    suspend fun getPTokenFromMultiPageViewer(index: Int): String? {
        if (!isMpvAvailable) return null
        return runSuspendCatching {
            EhEngine.getPTokenListFromMpv(galleryInfo.gid, galleryInfo.token).forEachIndexed { index, s ->
                spiderInfo.pTokenMap[index] = s
            }
            spiderInfo.pTokenMap[index]
        }.getOrElse {
            logcat(it)
            null
        }
    }

    suspend fun getPTokenFromInternet(index: Int): String? {
        val previewIndex = if (spiderInfo.previewPerPage > 0) {
            index / spiderInfo.previewPerPage
        } else {
            0
        }
        val url = getGalleryDetailUrl(galleryInfo.gid, galleryInfo.token, previewIndex)
        return runSuspendCatching {
            EhEngine.getPreviewList(url).run {
                readPreviews(previews, previewIndex, spiderInfo)
                spiderInfo.pTokenMap[index]
            }
        }.getOrElse {
            logcat(it)
            null
        }
    }

    @Synchronized
    private fun writeSpiderInfoToLocal() {
        if (!isReady) return
        spiderDen.downloadDir?.run { spiderInfo.write(resolve(SPIDER_INFO_FILENAME)) }
        spiderInfo.saveToCache()
    }

    private fun isStateDone(state: Int): Boolean = state == STATE_FINISHED || state == STATE_FAILED

    fun updatePageState(index: Int, @State state: Int, error: String? = null) {
        // 完成判定必须和计数在同一把锁里算准，否则并发线程会各自看到半成品状态，
        // 把「全部结束」重复通告出去
        val completion = synchronized(mPageStateLock) {
            val oldState = pageStates[index]
            pageStates[index] = state
            if (!isStateDone(oldState) && isStateDone(state)) {
                mDownloadedPages.incrementAndFetch()
            } else if (isStateDone(oldState) && !isStateDone(state)) {
                mDownloadedPages.decrementAndFetch()
            }
            if (oldState != STATE_FINISHED && state == STATE_FINISHED) {
                mFinishedPages.incrementAndFetch()
            } else if (oldState == STATE_FINISHED && state != STATE_FINISHED) {
                mFinishedPages.decrementAndFetch()
            }
            if (mDownloadedPages.load() == pageStates.size) {
                if (mFinishedPages.load() == pageStates.size) {
                    Completion.ALL_FINISHED
                } else if (mModeState.markAllFailedNotified()) {
                    // 只通告一次全部失败
                    Completion.ALL_FAILED
                } else {
                    Completion.NONE
                }
            } else {
                Completion.NONE
            }
        }

        // Notify listeners
        if (state == STATE_FAILED) {
            notifyPageFailure(index, error)
        } else if (state == STATE_FINISHED) {
            notifyPageSuccess(index)
        }
        when (completion) {
            // archiveJob 是 LAZY 任务，start() 幂等
            Completion.ALL_FINISHED -> archiveJob.start()
            Completion.ALL_FAILED -> notifyAllPageDownloaded(failed = true)
            Completion.NONE -> Unit
        }
    }

    @IntDef(MODE_READ, MODE_DOWNLOAD)
    @Retention
    annotation class Mode

    @IntDef(STATE_NONE, STATE_DOWNLOADING, STATE_FINISHED, STATE_FAILED)
    @Retention(AnnotationRetention.SOURCE)
    annotation class State
    interface OnSpiderListener {
        fun onGetPages(pages: Int) {}
        fun onFatal(error: FatalException) {}
        fun onPageDownload(index: Int, contentLength: Long, receivedSize: Long, bytesRead: Int) {}
        fun onPageSuccess(index: Int, finished: Int, downloaded: Int, total: Int) {}
        fun onPageFailure(index: Int, error: String?, finished: Int, downloaded: Int, total: Int) {}
        fun onFinish(finished: Int, downloaded: Int, total: Int, failed: Boolean) {}
        fun onPageReady(index: Int) {}
    }

    companion object {
        const val MODE_READ = 0
        const val MODE_DOWNLOAD = 1
        const val STATE_NONE = 0
        const val STATE_DOWNLOADING = 1
        const val STATE_FINISHED = 2
        const val STATE_FAILED = 3
        const val SPIDER_INFO_FILENAME = ".ehviewer"
        private val sQueenMap = mutableMapOf<Long, SpiderQueen>()

        fun obtainSpiderQueen(galleryInfo: GalleryInfo, @Mode mode: Int): SpiderQueen {
            val gid = galleryInfo.gid
            val queen = synchronized(sQueenMap) {
                val existing = sQueenMap[gid]
                val queen = if (existing != null && existing.isActive) {
                    existing
                } else {
                    SpiderQueen(galleryInfo).also { sQueenMap[gid] = it }
                }
                // 引用计数必须和 map 的查找在同一把锁里完成，
                // 否则 release 可能先看到 0 引用把 queen 摘掉，obtain 又拿到被摘掉的实例
                queen.setMode(mode)
                queen
            }
            return queen.apply {
                launch { updateMode() }
            }
        }

        fun releaseSpiderQueen(queen: SpiderQueen, @Mode mode: Int) {
            val shouldStop = synchronized(sQueenMap) {
                queen.clearMode(mode)
                if (queen.mReadReference == 0 && queen.mDownloadReference == 0) {
                    sQueenMap.remove(queen.galleryInfo.gid)
                    true
                } else {
                    false
                }
            }
            if (shouldStop) {
                queen.stop()
            } else {
                queen.launch { queen.updateMode() }
            }
        }
    }

    private val mWorkerScope = object {
        private val totalSemaphore = Semaphore(Settings.multiThreadDownload.value)
        private val preloadSemaphore = Semaphore(calculatePreloadSlots(Settings.multiThreadDownload.value))
        private val pTokenLock = Mutex()
        private var showKey: String? = null
        private val showKeyLock = Mutex()
        private val downloadDelay = Settings.downloadDelay.value.milliseconds
        private var lastRequestTime = TimeSource.Monotonic.markNow()
        val isDownloadMode: Boolean
            get() = mModeState.isDownloadMode

        fun updateRAList(
            list: List<Int>,
            aliveBound: IntRange = 0..Int.MAX_VALUE,
            allowDownloadMode: Boolean = false,
        ) {
            mModeState.preloadPages(
                list,
                aliveBound,
                { getPageState(it) == STATE_FINISHED },
                allowDownloadMode,
            ) {
                launchPageJob(it, force = false, isPreload = true)
            }
        }

        private fun launchPageJob(
            index: Int,
            force: Boolean,
            orgImg: Boolean = false,
            skipHath: Boolean = false,
            isPreload: Boolean = false,
        ): Job = launch {
            runCatching {
                if (isPreload) {
                    preloadSemaphore.withPermit {
                        totalSemaphore.withPermit {
                            doInJob(index, force, orgImg, skipHath)
                        }
                    }
                } else {
                    totalSemaphore.withPermit { doInJob(index, force, orgImg, skipHath) }
                }
            }.onFailure {
                if (it is CancellationException) {
                    if (mReadReference > 0) {
                        logcat(WORKER_DEBUG_TAG) { "Download image $index cancelled" }
                        if (it.message != FORCE_RETRY) {
                            updatePageState(index, STATE_NONE)
                        }
                    }
                    throw it
                }
                updatePageState(index, STATE_FAILED, it.displayString())
            }
        }

        fun launch(index: Int, force: Boolean = false, orgImg: Boolean) {
            check(index in 0 until size)
            if (!force && getPageState(index) == STATE_FINISHED) return notifyPageReady(index)
            launch {
                val ready = mModeState.awaitPageReady(
                    index,
                    force,
                    orgImg,
                    { getPageState(index) == STATE_FINISHED },
                ) { skipHath -> launchPageJob(index, force, orgImg, skipHath) }
                if (ready) notifyPageReady(index)
            }
        }

        private suspend fun doInJob(index: Int, force: Boolean, orgImg: Boolean, skipHath: Boolean) {
            suspend fun getPToken(index: Int): String? {
                if (!isReady || index !in 0 until size) return null
                return spiderInfo.pTokenMap[index]
                    ?: getPTokenFromMultiPageViewer(index)
                    ?: getPTokenFromInternet(index)
                    // Preview size may changed, so try to get pToken twice
                    ?: getPTokenFromInternet(index)
            }
            if (!force && index in spiderDen) {
                return updatePageState(index, STATE_FINISHED)
            }
            val cachedToken = if (isReady && index in 0 until size) spiderInfo.pTokenMap[index] else null
            val previousCachedToken = if (isReady && (index - 1) in 0 until size) spiderInfo.pTokenMap[index - 1] else null
            val needDelay = shouldApplyTokenDelay(isTokenCached = cachedToken != null, isDownloadMode = isDownloadMode)

            val pToken: String
            val previousPToken: String?
            if (!needDelay && cachedToken != null) {
                pToken = cachedToken
                previousPToken = previousCachedToken ?: getPToken(index - 1)
            } else {
                pTokenLock.withLock {
                    pToken = getPToken(index) ?: return updatePageState(index, STATE_FAILED, pTokenFailedMessage)
                    previousPToken = getPToken(index - 1)

                    if (needDelay) {
                        delay(downloadDelay - lastRequestTime.elapsedNow())
                        lastRequestTime = TimeSource.Monotonic.markNow()
                    }
                }
            }
            updatePageState(index, STATE_DOWNLOADING)

            var skipHathKey: String? = null
            var originImageUrl: String? = null
            var error: String? = null
            var forceHtml = false
            val original = Settings.downloadOriginImage.value || orgImg
            runSuspendCatching {
                repeat(3) { retries ->
                    var imageUrl: String? = null
                    var localShowKey: String?

                    showKeyLock.withLock {
                        localShowKey = showKey
                        if (localShowKey == null || forceHtml) {
                            // Skipping H@H costs 50 points, only use it as last resort
                            val pageUrl = EhUrl.getPageUrl(galleryInfo.gid, index, pToken, skipHathKey)
                            EhEngine.getGalleryPage(pageUrl, galleryInfo.gid, galleryInfo.token)
                                .let { result ->
                                    check509(result.imageUrl)
                                    imageUrl = result.imageUrl
                                    skipHathKey = result.skipHathKey
                                    originImageUrl = result.originImageUrl
                                    localShowKey = result.showKey
                                    showKey = result.showKey
                                }
                        }
                    }

                    if (imageUrl == null) {
                        runSuspendCatching {
                            EhEngine.getGalleryPageApi(
                                galleryInfo.gid,
                                index,
                                pToken,
                                localShowKey,
                                previousPToken,
                            )
                        }.getOrElse {
                            if (it is FatalException) throw it
                            forceHtml = true
                            return@repeat
                        }.let {
                            check509(it.imageUrl)
                            imageUrl = it.imageUrl
                            skipHathKey = it.skipHathKey
                            originImageUrl = it.originImageUrl
                        }
                    }

                    if (retries == 0 && skipHath) {
                        forceHtml = true
                        return@repeat
                    }

                    val (targetImageUrl, referer) = if (original && originImageUrl != null) {
                        if (retries == 1 && skipHathKey != null) {
                            originImageUrl += "?nl=$skipHathKey"
                        }
                        val pageUrl = EhUrl.getPageUrl(galleryInfo.gid, index, pToken)
                        EhEngine.getOriginalImageUrl(originImageUrl!!, pageUrl) to referer
                    } else {
                        // Original image url won't change, so only set forceHtml in this case
                        forceHtml = true
                        imageUrl to null
                    }
                    checkNotNull(targetImageUrl)

                    runCatching {
                        logcat(WORKER_DEBUG_TAG) { "Start download image $index" }
                        spiderDen.makeHttpCallAndSaveImage(
                            index,
                            targetImageUrl,
                            referer,
                            this@SpiderQueen::notifyPageDownload.partially1(index),
                        )
                        logcat(WORKER_DEBUG_TAG) { "Download image $index succeed" }
                        updatePageState(index, STATE_FINISHED)
                        return
                    }.onFailure {
                        spiderDen.removeIntermediateFiles(index)
                        logcat(WORKER_DEBUG_TAG) { "Download image $index failed" }
                        when (it) {
                            is CancellationException, is FileNotFoundException -> throw it
                        }
                        error = it.displayString()
                        delay(calculateBackoffDelay(retries))
                    }
                }
            }.onFailure {
                if (it is FatalException) notifyFatal(it)
                error = it.displayString()
            }
            updatePageState(index, STATE_FAILED, error)
        }
    }
    private val pTokenFailedMessage = appCtx.getString(R.string.error_get_ptoken_error)
}

internal class SpiderModeState {
    private class PageJob(val job: Job) {
        @Volatile
        var cancelledForModeExit: CompletableDeferred<Unit>? = null
    }

    @Volatile
    var isDownloadMode = false
        private set

    private var allFailedNotified = false
    private var modeExitSignal: CompletableDeferred<Unit>? = null
    private val jobs = hashMapOf<Int, PageJob>()

    fun enterDownloadMode(schedule: () -> Unit) {
        val entered = synchronized(this) {
            if (isDownloadMode) return
            allFailedNotified = false
            modeExitSignal = CompletableDeferred()
            isDownloadMode = true
            true
        }
        if (entered) {
            try {
                schedule()
            } catch (t: Throwable) {
                synchronized(this) {
                    if (isDownloadMode) {
                        isDownloadMode = false
                        modeExitSignal?.completeExceptionally(t)
                        modeExitSignal = null
                    }
                }
                throw t
            }
        }
    }

    suspend fun exitDownloadMode(onJobsCancelled: suspend () -> Unit = {}) {
        val (modeExited, jobsToCancel) = synchronized(this) {
            if (!isDownloadMode) return
            val signal = modeExitSignal ?: CompletableDeferred<Unit>().also { modeExitSignal = it }
            val jobsToCancel = jobs.values.toSet().also { currentJobs ->
                currentJobs.forEach { it.cancelledForModeExit = signal }
            }
            signal to jobsToCancel
        }
        withContext(NonCancellable) {
            try {
                jobsToCancel.forEach { it.job.cancel() }
                jobsToCancel.map { it.job }.joinAll()
                onJobsCancelled()
            } finally {
                synchronized(this@SpiderModeState) {
                    jobs.entries.removeAll { (_, job) -> job in jobsToCancel }
                    allFailedNotified = false
                    isDownloadMode = false
                    modeExitSignal = null
                    modeExited.complete(Unit)
                }
            }
        }
    }

    fun preloadPages(
        pages: List<Int>,
        aliveBound: IntRange,
        isPageReady: (Int) -> Boolean,
        allowDownloadMode: Boolean = false,
        launchWorker: (Int) -> Job,
    ) {
        val readyPages = pages.filterTo(hashSetOf(), isPageReady)
        synchronized(this) {
            if (isDownloadMode && !allowDownloadMode) return
            val currentModeExitSignal = if (isDownloadMode) modeExitSignal else null
            jobs.forEach { (index, pageJob) ->
                if (index !in aliveBound) pageJob.job.cancel()
            }
            pages.forEach { index ->
                if (index !in readyPages && jobs[index]?.job?.isActive != true) {
                    jobs[index] = PageJob(launchWorker(index)).also {
                        it.cancelledForModeExit = currentModeExitSignal
                    }
                }
            }
        }
    }

    suspend fun awaitPageReady(
        index: Int,
        force: Boolean,
        orgImg: Boolean,
        isPageReady: () -> Boolean,
        launchWorker: (skipHath: Boolean) -> Job,
    ): Boolean {
        while (true) {
            if (!force && isPageReady()) return true
            val pageJob = synchronized(this) {
                val currentJob = jobs[index]
                if (isDownloadMode) {
                    currentJob?.cancelledForModeExit = modeExitSignal
                    currentJob
                } else {
                    val skipHath = force && !orgImg && currentJob?.job?.isActive == true
                    if (force) currentJob?.job?.cancel(CancellationException(FORCE_RETRY))
                    if (currentJob?.job?.isActive == true) {
                        currentJob
                    } else {
                        PageJob(launchWorker(skipHath)).also { jobs[index] = it }
                    }
                }
            } ?: return isPageReady()
            pageJob.job.join()
            if (isPageReady()) return true
            val modeExited = pageJob.cancelledForModeExit
            if (modeExited == null) return false
            modeExited.await()
        }
    }

    @Synchronized
    fun markAllFailedNotified(): Boolean {
        if (allFailedNotified) return false
        allFailedNotified = true
        return true
    }
}

fun calculateBackoffDelay(retries: Int, baseDelayMs: Long = 500L, maxDelayMs: Long = 8000L): Long {
    val safeRetries = retries.coerceAtLeast(0).coerceAtMost(5)
    val factor = 1L shl safeRetries
    return (baseDelayMs * factor).coerceAtMost(maxDelayMs)
}

fun calculatePreloadSlots(maxConcurrent: Int): Int = (maxConcurrent - 1).coerceAtLeast(1)

fun shouldAutoRetry(retryCount: Int, maxRetries: Int = 2): Boolean = retryCount < maxRetries

fun calculateAutoRetryDelay(retryCount: Int, baseDelayMs: Long = 1000L): Long = baseDelayMs * (retryCount + 1)

private val Url509Regex = Regex("https://(?:ehgt\\.org/|exhentai\\.org/im)g/509s?\\.gif")
private const val FORCE_RETRY = "Force retry"
private const val WORKER_DEBUG_TAG = "SpiderQueenWorker"

private fun check509(url: String) {
    if (Url509Regex.matches(url)) throw QuotaExceededException()
}

fun shouldApplyTokenDelay(isTokenCached: Boolean, isDownloadMode: Boolean): Boolean {
    if (isDownloadMode) return true
    return !isTokenCached
}
