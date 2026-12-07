package com.enaboapps.switchify.backend.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Moves app files into device protected storage so they can be read before the device is unlocked.
 */
class FileManager private constructor(context: Context) {
    private val tag = "FileManager"
    private val protectedContext: Context = context.applicationContext
        .createDeviceProtectedStorageContext()
        ?: throw IllegalStateException("Failed to create device protected storage context")

    companion object {
        fun create(context: Context): FileManager = FileManager(context)
    }

    /**
     * Migrates files from regular storage to device protected storage.
     *
     * @param context The application context
     * @return Result indicating success or failure
     */
    suspend fun migrateFromRegularStorage(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val regularDir = context.applicationContext.filesDir
            if (!regularDir.exists() || !regularDir.isDirectory) {
                return@withContext Result.success(Unit)
            }

            regularDir.listFiles()?.forEach { file ->
                val targetFile = File(protectedContext.filesDir, file.name)
                if (!targetFile.exists()) {
                    file.copyTo(targetFile, overwrite = true)
                }
                file.delete()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(tag, "Error migrating to protected storage", e)
            Result.failure(e)
        }
    }
}
