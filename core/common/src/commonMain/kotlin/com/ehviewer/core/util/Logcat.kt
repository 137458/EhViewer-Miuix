package com.ehviewer.core.util

// 平台无关的日志出口；message 以 lambda 透传保持惰性求值。
enum class LogPriority {
    VERBOSE,
    DEBUG,
    INFO,
    WARN,
    ERROR,
    ASSERT,
}

expect fun platformLog(tag: String, priority: LogPriority, message: () -> String)

inline fun logcat(tag: String, priority: LogPriority = LogPriority.DEBUG, noinline message: () -> String) {
    platformLog(tag, priority, message)
}

inline fun Any.logcat(priority: LogPriority = LogPriority.DEBUG, noinline message: () -> String) {
    platformLog(this::class.simpleName ?: "Unknown", priority, message)
}

fun logcat(tag: String, throwable: Throwable) {
    platformLog(tag, LogPriority.ERROR) { throwable.stackTraceToString() }
}

fun Any.logcat(throwable: Throwable) {
    platformLog(this::class.simpleName ?: "Unknown", LogPriority.ERROR) { throwable.stackTraceToString() }
}
