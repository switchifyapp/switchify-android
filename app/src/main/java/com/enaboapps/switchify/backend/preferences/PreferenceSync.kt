package com.enaboapps.switchify.backend.preferences

import android.content.SharedPreferences
import android.util.Log
import androidx.core.content.edit
import com.enaboapps.switchify.backend.supabase.SupabaseClient
import com.enaboapps.switchify.backend.supabase.SupabaseManager
import com.enaboapps.switchify.pc.storage.LegacyPcDataCleanup
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionSource
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Manages synchronization between local SharedPreferences and Supabase PostgreSQL.
 * Handles automatic syncing of user preferences across devices with support for
 * real-time updates and type-safe storage.
 */
class PreferenceSync private constructor() {
    private var sharedPreferences: SharedPreferences? = null
    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var isInitialized = false
    private var authObserverStarted = false

    companion object {
        private const val TAG = "PreferenceSync"

        @Volatile
        private var instance: PreferenceSync? = null

        fun getInstance(): PreferenceSync {
            return instance ?: synchronized(this) {
                instance ?: PreferenceSync().also { instance = it }
            }
        }
    }

    fun initialize(preferences: SharedPreferences) {
        sharedPreferences = preferences
        isInitialized = true
        startAuthObserver()
    }

    /**
     * Starts observing authentication state changes for automatic preference sync.
     */
    private fun startAuthObserver() {
        if (authObserverStarted) return

        authObserverStarted = true
        Log.d(TAG, "Starting authentication state observer")

        coroutineScope.launch {
            try {
                SupabaseClient.client.auth.sessionStatus.collect { sessionStatus ->
                    Log.d(TAG, "🔐 Auth state changed: ${sessionStatus.javaClass.simpleName}")

                    when (sessionStatus) {
                        is SessionStatus.Authenticated -> {
                            val source = sessionStatus.source
                            Log.i(TAG, "🟢 User authenticated - source: ${source.javaClass.simpleName}")
                            if (!shouldSmartSync(source)) {
                                Log.d(TAG, "Skipping smart sync for session source $source")
                                return@collect
                            }
                            Log.i(
                                TAG,
                                "⏳ Pausing SyncQueue and starting smart sync with 3s delay..."
                            )
                            // Pause sync queue to prevent conflicts during initial sync
                            SyncQueue.getInstance().pause()
                            // Wait for Supabase to fully initialize
                            coroutineScope.launch {
                                Log.d(TAG, "⏱️  Waiting 3 seconds for Supabase initialization...")
                                delay(3000)
                                Log.d(TAG, "🚀 Starting smart sync process...")
                                performSmartSync()
                            }
                        }

                        is SessionStatus.NotAuthenticated -> {
                            Log.i(TAG, "🔴 User signed out - clearing sync queue")
                            SyncQueue.getInstance().clearQueue()
                        }

                        SessionStatus.Initializing -> {
                            Log.d(TAG, "🔄 Session initializing...")
                        }

                        is SessionStatus.RefreshFailure -> {
                            Log.w(TAG, "⚠️  Session refresh failure")
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error in auth state observer", e)
            }
        }
    }

    /**
     * Only a fresh sign-in or a session restored from storage should trigger a full
     * pull; access-token refreshes also emit Authenticated and must not pause the queue.
     */
    private fun shouldSmartSync(source: SessionSource): Boolean = when (source) {
        is SessionSource.Refresh,
        is SessionSource.UserChanged,
        is SessionSource.UserIdentitiesChanged -> false

        else -> true
    }

    /**
     * Performs smart sync: pull from Supabase, if empty assume new user and push local prefs.
     */
    private suspend fun performSmartSync() {
        if (!checkInitialized()) {
            Log.w(TAG, "Smart sync aborted - PreferenceSync not initialized")
            return
        }

        try {
            Log.i(TAG, "=== SMART SYNC START ===")
            Log.d(TAG, "User authenticated, beginning smart sync process")

            // Pull preferences from Supabase
            Log.d(TAG, "Step 1: Pulling preferences from Supabase...")
            val result = SupabaseManager.getInstance().getUserPreferences()

            result.fold(
                onSuccess = { downloadedPrefs ->
                    Log.d(TAG, "Successfully retrieved preferences from Supabase")
                    Log.d(TAG, "Downloaded preferences count: ${downloadedPrefs.size}")

                    if (downloadedPrefs.isEmpty()) {
                        Log.i(TAG, "Step 2: Empty remote preferences detected - NEW USER")
                        Log.d(TAG, "Proceeding to push local preferences to Supabase")
                        pushLocalPreferences()
                    } else {
                        Log.i(TAG, "Step 2: Remote preferences found - EXISTING USER")
                        Log.d(TAG, "Downloaded preference keys: ${downloadedPrefs.keys}")
                        Log.d(TAG, "Proceeding to apply downloaded preferences locally")
                        applySettings(downloadedPrefs)
                    }
                },
                onFailure = { e ->
                    Log.e(TAG, "Step 2: Failed to retrieve preferences during smart sync", e)
                    Log.w(TAG, "Error type: ${e.javaClass.simpleName}, message: ${e.message}")
                    Log.i(TAG, "Step 3: Leaving remote preferences untouched until the next successful pull")
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Critical error during smart sync", e)
            Log.e(TAG, "Error type: ${e.javaClass.simpleName}, message: ${e.message}")
        } finally {
            // Always resume sync queue after smart sync completes
            Log.i(TAG, "Step 4: Smart sync process completed - resuming sync queue")
            Log.i(TAG, "=== SMART SYNC END ===")
            SyncQueue.getInstance().resume()
        }
    }

    /**
     * Pushes current local preferences to Supabase.
     */
    private suspend fun pushLocalPreferences() {
        try {
            Log.d(TAG, "Reading local preferences...")
            val localPrefs = getAllPreferences()

            if (localPrefs?.isNotEmpty() == true) {
                Log.i(TAG, "Found ${localPrefs.size} local preferences to push")
                Log.d(TAG, "Local preference keys: ${localPrefs.keys}")
                Log.d(TAG, "Uploading local preferences to Supabase...")

                val result = SupabaseManager.getInstance().saveUserPreferences(localPrefs)
                result.fold(
                    onSuccess = {
                        Log.i(TAG, "✅ Local preferences pushed successfully to Supabase")
                        Log.d(TAG, "Successfully uploaded ${localPrefs.size} preferences")
                    },
                    onFailure = { e ->
                        Log.e(TAG, "❌ Failed to push local preferences to Supabase", e)
                        Log.w(TAG, "Error type: ${e.javaClass.simpleName}, message: ${e.message}")
                    }
                )
            } else {
                Log.w(TAG, "No local preferences found to push")
                Log.d(TAG, "Local preferences result: ${localPrefs?.size ?: "null"}")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Critical error while pushing local preferences", e)
            Log.e(TAG, "Error type: ${e.javaClass.simpleName}, message: ${e.message}")
        }
    }

    private fun checkInitialized(): Boolean {
        if (!isInitialized) {
            Log.w(TAG, "PreferenceSync not initialized. Call initialize() first.")
            return false
        }
        return true
    }


    /**
     * Uploads batched preference changes to Supabase.
     * Used by SyncQueue for efficient batched uploads.
     */
    suspend fun uploadBatchedChanges(changes: Map<String, Any>): Result<Unit> {
        if (!checkInitialized()) {
            return Result.failure(Exception("PreferenceSync not initialized"))
        }

        return try {
            val filteredChanges = changes.filterKeys(PreferenceSyncPolicy::isSyncable)

            if (filteredChanges.isEmpty()) {
                Log.d(TAG, "No valid changes to upload after filtering")
                return Result.success(Unit)
            }

            // Get current preferences and merge with changes
            val currentPrefs = getAllPreferences() ?: emptyMap()
            val mergedPrefs = currentPrefs + filteredChanges

            val result = SupabaseManager.getInstance().saveUserPreferences(mergedPrefs)
            result.fold(
                onSuccess = {
                    Log.i(TAG, "Batched changes uploaded successfully: ${filteredChanges.keys}")
                    Result.success(Unit)
                },
                onFailure = { e ->
                    Log.e(TAG, "Error uploading batched changes", e)
                    Result.failure(e)
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error uploading batched changes", e)
            Result.failure(e)
        }
    }

    /**
     * Gets all non-blacklisted preferences with supported types.
     */
    private fun getAllPreferences(): Map<String, Any>? {
        val prefs = sharedPreferences ?: return null
        return syncableValuesLoggingUnsupported(prefs.all)
    }

    private fun syncableValuesLoggingUnsupported(values: Map<String, Any?>): Map<String, Any> {
        val syncable = PreferenceSyncPolicy.syncableValues(values)
        values.keys
            .filter { it !in syncable && PreferenceSyncPolicy.isSyncable(it) && values[it] != null }
            .forEach { Log.w(TAG, "Unsupported type for key: $it") }
        return syncable
    }

    /**
     * Applies settings to SharedPreferences with type conversion.
     */
    private fun applySettings(settings: Map<String, Any>) {
        val prefs = sharedPreferences ?: return
        val syncable = syncableValuesLoggingUnsupported(settings)
        prefs.edit {
            syncable.forEach { (key, value) ->
                when (value) {
                    is String -> putString(key, value)
                    is Boolean -> putBoolean(key, value)
                    is Long -> putLong(key, value)
                    is Float -> putFloat(key, value)
                    is Int -> putInt(key, value)
                }
            }
        }
    }
}

/**
 * Decides which preferences take part in cloud sync. Kept free of Android types so it can be unit tested.
 */
internal object PreferenceSyncPolicy {
    fun isSyncable(key: String): Boolean =
        key !in PreferenceManager.Keys.BLACKLISTED_KEYS && key !in LegacyPcDataCleanup.LEGACY_PREFERENCE_KEYS

    /**
     * Keeps the syncable keys whose values are a type SharedPreferences and the server both store.
     */
    fun syncableValues(values: Map<String, Any?>): Map<String, Any> = buildMap {
        values.forEach { (key, value) ->
            if (!isSyncable(key)) return@forEach
            when (value) {
                is String, is Boolean, is Int, is Long, is Float -> put(key, value)
                else -> Unit
            }
        }
    }
}
