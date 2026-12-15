package com.hippo.ehviewer.download

internal inline fun <Session : Any> runIfCurrentDownloadSession(
    currentSession: Session?,
    callbackSession: Session,
    action: () -> Unit,
): Boolean {
    if (currentSession !== callbackSession) return false
    action()
    return true
}
