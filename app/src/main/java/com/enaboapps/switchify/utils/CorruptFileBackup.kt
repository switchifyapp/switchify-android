package com.enaboapps.switchify.utils

import java.io.File

private const val CORRUPT_SUFFIX = ".corrupt"

fun File.backUpAsCorrupt() {
    val backup = File(parentFile, "$name$CORRUPT_SUFFIX")
    if (backup.exists()) check(backup.delete())
    check(renameTo(backup))
}
