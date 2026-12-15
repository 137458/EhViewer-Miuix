package com.ehviewer.core.database.dao

// 将用户输入转成 LIKE 字面量：配合 ESCAPE '\'，% 与 _ 只匹配自身，反斜杠本身也需转义。
internal fun escapeLikeLiteral(value: String): String = buildString(value.length) {
    for (c in value) {
        if (c == '\\' || c == '%' || c == '_') append('\\')
        append(c)
    }
}
