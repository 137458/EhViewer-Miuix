package com.hippo.ehviewer.ui.tools

import com.hippo.ehviewer.download.DownloadService
import com.hippo.ehviewer.util.InternalIntentGuard
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntentPolicyTest {
    private val restricted = setOf("com.hippo.ehviewer.action.INSTALL_UPDATE", DownloadService.ACTION_START_DOWNLOADSCENE)
    private val token = "process-token"
    private val installAction = "com.hippo.ehviewer.action.INSTALL_UPDATE"

    @Test
    fun restrictedActionWithMatchingTokenIsTrusted() {
        assertTrue(IntentPolicy.isInternalIntentTrusted(installAction, token, token, restricted))
    }

    @Test
    fun restrictedActionWithoutTokenIsRejected() {
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, null, token, restricted))
    }

    @Test
    fun restrictedActionWithForeignTokenIsRejected() {
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, "forged-token", token, restricted))
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, "", token, restricted))
    }

    @Test
    fun restrictedActionWithBlankExpectedTokenIsRejected() {
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, "", "", restricted))
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, null, null, restricted))
    }

    @Test
    fun updateNotificationTokenRemainsTrustedAfterProcessRestart() {
        var persistedToken: String? = null
        var generatedTokens = 0
        val writeToken: (String) -> Boolean = { value ->
            persistedToken = value
            true
        }
        val createToken = {
            generatedTokens++
            "persistent-update-token-$generatedTokens"
        }

        val tokenEmbeddedInNotification = InternalIntentGuard.getOrCreatePersistentToken(
            read = { persistedToken },
            write = writeToken,
            create = createToken,
        )
        val tokenLoadedAfterRestart = InternalIntentGuard.getOrCreatePersistentToken(
            read = { persistedToken },
            write = writeToken,
            create = createToken,
        )

        assertEquals(1, generatedTokens)
        assertEquals(tokenEmbeddedInNotification, tokenLoadedAfterRestart)
        assertTrue(
            IntentPolicy.isInternalIntentTrusted(
                installAction,
                tokenEmbeddedInNotification,
                tokenLoadedAfterRestart,
                restricted,
            ),
        )
    }

    @Test
    fun downloadNotificationTokenRemainsTrustedAfterProcessRestart() {
        var persistedToken: String? = null
        var generatedTokens = 0
        val writeToken: (String) -> Boolean = { value ->
            persistedToken = value
            true
        }
        val createToken = {
            generatedTokens++
            "persistent-download-token-$generatedTokens"
        }

        val tokenEmbeddedInNotification = InternalIntentGuard.getOrCreatePersistentToken(
            read = { persistedToken },
            write = writeToken,
            create = createToken,
        )
        val tokenLoadedAfterRestart = InternalIntentGuard.getOrCreatePersistentToken(
            read = { persistedToken },
            write = writeToken,
            create = createToken,
        )

        assertEquals(1, generatedTokens)
        assertEquals(tokenEmbeddedInNotification, tokenLoadedAfterRestart)
        assertTrue(
            IntentPolicy.isInternalIntentTrusted(
                DownloadService.ACTION_START_DOWNLOADSCENE,
                tokenEmbeddedInNotification,
                tokenLoadedAfterRestart,
                restricted,
            ),
        )
        assertFalse(
            IntentPolicy.isInternalIntentTrusted(
                DownloadService.ACTION_START_DOWNLOADSCENE,
                "process-token-before-restart",
                tokenLoadedAfterRestart,
                restricted,
            ),
        )
        assertFalse(
            IntentPolicy.isInternalIntentTrusted(
                DownloadService.ACTION_START_DOWNLOADSCENE,
                InternalIntentGuard.token,
                tokenLoadedAfterRestart,
                restricted,
            ),
        )
    }

    @Test
    fun notificationTokenIsNotIssuedWhenPersistenceFails() {
        val token = InternalIntentGuard.getOrCreatePersistentToken(
            read = { null },
            write = { false },
            create = { "unpersisted-token" },
        )

        assertNull(token)
        assertFalse(IntentPolicy.isInternalIntentTrusted(installAction, "unpersisted-token", token, restricted))
        assertFalse(
            IntentPolicy.isInternalIntentTrusted(
                DownloadService.ACTION_START_DOWNLOADSCENE,
                InternalIntentGuard.token,
                token,
                restricted,
            ),
        )
    }

    @Test
    fun unrelatedActionNeedsNoToken() {
        assertTrue(IntentPolicy.isInternalIntentTrusted("android.intent.action.VIEW", null, token, restricted))
        assertTrue(IntentPolicy.isInternalIntentTrusted(null, null, token, restricted))
    }

    @Test
    fun fileInsideProtectedDirIsRejected() {
        val dirs = listOf("/data/user/0/com.hippo.ehviewer/files", "/data/user/0/com.hippo.ehviewer/cache")
        assertTrue(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/files/db/eh.db", dirs))
        assertTrue(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/files", dirs))
        assertTrue(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/cache/img.tmp", dirs))
    }

    @Test
    fun fileOutsideProtectedDirIsAccepted() {
        val dirs = listOf("/data/user/0/com.hippo.ehviewer/files")
        assertFalse(IntentPolicy.isInsideAnyDir("/storage/emulated/0/Download/a.cbz", dirs))
        // 同前缀但不是子目录
        assertFalse(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/filesX/a", dirs))
        assertFalse(IntentPolicy.isInsideAnyDir(null, dirs))
        assertFalse(IntentPolicy.isInsideAnyDir("", dirs))
    }

    @Test
    fun relativeTraversalCannotEscapeProtectedDir() {
        val dirs = listOf("/data/user/0/com.hippo.ehviewer/files")
        assertFalse(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/files/../../../sdcard/a", dirs))
        assertTrue(IntentPolicy.isInsideAnyDir("/data/user/0/com.hippo.ehviewer/files/./sub/../sub/b", dirs))
    }

    @Test
    fun windowsSeparatorsAreNormalized() {
        val dirs = listOf("/data/user/0/com.hippo.ehviewer/files")
        assertTrue(IntentPolicy.isInsideAnyDir("\\data\\user\\0\\com.hippo.ehviewer\\files\\a", dirs))
    }
}
