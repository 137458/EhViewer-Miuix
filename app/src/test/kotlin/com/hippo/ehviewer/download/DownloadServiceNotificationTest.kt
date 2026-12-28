package com.hippo.ehviewer.download

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class DownloadServiceNotificationTest {

    @Test
    fun activityPendingIntentSpecsHaveDistinctIdentityForProgressAndCompletion() {
        val progress = notificationActivityPendingIntentSpec(NotificationActivityIntent.DOWNLOADING)
        val completed = notificationActivityPendingIntentSpec(NotificationActivityIntent.DOWNLOADED)

        assertEquals(DownloadService.ACTION_START_DOWNLOADSCENE, progress.action)
        assertEquals(DownloadService.ACTION_START_DOWNLOADSCENE, completed.action)
        assertNotEquals(progress, completed)
        assertNotEquals(progress.requestCode, completed.requestCode)
    }
}
