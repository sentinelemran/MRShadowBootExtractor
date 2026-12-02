package com.shadow.info.util

fun tr(isBangla: Boolean, enText: String, bnText: String): String {
    return if (isBangla) bnText else enText
}
