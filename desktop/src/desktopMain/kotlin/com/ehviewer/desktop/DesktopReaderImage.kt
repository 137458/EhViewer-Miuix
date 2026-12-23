package com.ehviewer.desktop

import java.io.IOException

internal fun requireReaderImageUrl(value: String?): String = value
    ?.trim()
    ?.takeIf(String::isNotEmpty)
    ?: throw IOException("No image URL found")
