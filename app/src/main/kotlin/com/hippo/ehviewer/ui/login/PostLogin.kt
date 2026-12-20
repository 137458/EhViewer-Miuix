package com.hippo.ehviewer.ui.login

import com.ehviewer.core.network.EhCookieStore
import com.ehviewer.core.util.logcat
import com.hippo.ehviewer.Settings
import com.hippo.ehviewer.client.EhEngine
import com.hippo.ehviewer.client.EhUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.tarsin.coroutines.runSuspendCatching

suspend fun CoroutineScope.refreshAccountInfo() = runSuspendCatching {
    with(EhEngine.getProfile()) {
        Settings.displayName.value = displayName
        Settings.avatar.value = avatar
    }
}.onFailure {
    logcat(it)
}

suspend fun postLogin() = withContext(Dispatchers.IO) {
    // 登录成功后立即把身份 Cookie 同步到 exhentai
    EhCookieStore.syncExCookies()

    coroutineScope {
        launch { refreshAccountInfo() }

        // For the `star` cookie
        runSuspendCatching {
            EhEngine.getNews(false)
        }.onFailure {
            logcat(it)
        }

        // Get cookies for image limits
        launch {
            runSuspendCatching {
                EhEngine.getUConfig(EhUrl.SITE_E)
                EhCookieStore.flush()
            }.onFailure {
                logcat(it)
            }
        }

        // Sad panda check
        runSuspendCatching {
            EhEngine.getUConfig(EhUrl.SITE_EX)
            EhCookieStore.flush()
            Settings.gallerySite.value = EhUrl.SITE_EX
        }.onFailure {
            Settings.gallerySite.value = EhUrl.SITE_E
        }

        Settings.hasSignedIn.value = true
        Settings.needSignIn.value = false
    }
}
