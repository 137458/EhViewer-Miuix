package com.hippo.ehviewer.util

import android.content.Context
import android.util.Base64
import java.security.SecureRandom
import java.util.UUID
import splitties.init.appCtx

/**
 * App 内部 Intent / PendingIntent 的进程级标记。
 *
 * 普通内部动作使用进程级 nonce；需要跨进程生命周期的通知动作使用应用私有持久令牌。
 */
object InternalIntentGuard {
    const val EXTRA_TOKEN = "eh_internal_token"

    private const val PREFERENCES_NAME = "internal_intent_guard"
    private const val TOKEN_KEY = "token"

    val token: String = UUID.randomUUID().toString()

    val persistentToken: String? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        runCatching {
            val preferences = appCtx.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            getOrCreatePersistentToken(
                read = { preferences.getString(TOKEN_KEY, null) },
                write = { value -> preferences.edit().putString(TOKEN_KEY, value).commit() },
                create = {
                    ByteArray(32).also(SecureRandom()::nextBytes).let {
                        Base64.encodeToString(it, Base64.NO_WRAP or Base64.NO_PADDING or Base64.URL_SAFE)
                    }
                },
            )
        }.getOrNull()
    }

    internal fun getOrCreatePersistentToken(
        read: () -> String?,
        write: (String) -> Boolean,
        create: () -> String,
    ): String? {
        read()?.takeIf(String::isNotBlank)?.let { return it }
        val token = create()
        return token.takeIf { write(it) }
    }
}
