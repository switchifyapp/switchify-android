package com.enaboapps.switchify.service.gestures.patterns.store

import android.content.Context
import android.util.Log
import com.enaboapps.switchify.service.gestures.data.GestureData
import com.enaboapps.switchify.service.gestures.patterns.model.GesturePattern
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Class responsible for managing gesture patterns, including saving to and loading from a file.
 *
 * @property context The application context (automatically converted from any context).
 */
class GesturePatternStore(context: Context) {
    private val context: Context = context.applicationContext
    private val database = GesturePatternDatabase.getDatabase(this.context)
    private val dao = database.gesturePatternDao()

    companion object {
        private const val TAG = "GesturePatternStore"
    }

    suspend fun isEmpty(): Boolean = dao.getAllPatterns().first().isEmpty()

    /**
     * Adds a new pattern to the database.
     *
     * @param name The name of the pattern.
     * @param gestures The list of gestures in the pattern.
     * @return The ID of the newly added pattern, or null if it could not be saved.
     */
    suspend fun addPattern(name: String, gestures: List<GestureData>): String? =
        logFailure(LogEvent.PatternStoreWriteFailed, "add_pattern_failed", fallback = null) {
            val newPattern = GesturePattern(gestures = gestures, name = name)
            withContext(Dispatchers.IO) {
                database.withTransaction {
                    val maxOrder = dao.getMaxOrder() ?: -1
                    dao.insertPattern(
                        GesturePatternEntity.fromGesturePattern(
                            newPattern,
                            order = maxOrder + 1
                        )
                    )
                    dao.insertGestures(gestures.map {
                        GestureDataEntity.fromGestureData(newPattern.id, it)
                    })
                }
            }
            newPattern.id
        }

    /**
     * Removes a pattern from the database.
     *
     * @param id The ID of the pattern to be removed.
     */
    suspend fun removePattern(id: String): Unit =
        logFailure(LogEvent.PatternStoreWriteFailed, "remove_pattern_failed", Unit, mapOf("pattern_id" to id)) {
            withContext(Dispatchers.IO) {
                dao.deleteGesturesForPattern(id)
                dao.deletePatternById(id)
            }
        }

    /**
     * Updates just the name of an existing pattern in the database, leaving its gestures as stored.
     *
     * @param id The ID of the pattern to be updated.
     * @param name The new name for the pattern.
     */
    suspend fun updatePatternName(id: String, name: String): Unit =
        logFailure(LogEvent.PatternStoreWriteFailed, "update_pattern_name_failed", Unit, mapOf("pattern_id" to id)) {
            withContext(Dispatchers.IO) {
                dao.updatePatternName(id, name)
            }
        }

    /**
     * Retrieves all patterns from local storage, skipping any with a gesture type this version does not know.
     *
     * @return The list of all readable patterns.
     */
    suspend fun getPatterns(): List<GesturePattern> =
        logFailure(LogEvent.PatternStoreReadFailed, "get_patterns_failed", fallback = emptyList()) {
            val storedPatterns = dao.getAllPatterns().first()
            val patterns = storedPatterns.mapNotNull { it.toGesturePattern() }
            val skippedCount = storedPatterns.size - patterns.size
            if (skippedCount > 0) {
                Log.w(TAG, "Skipped $skippedCount patterns with unknown gesture types")
                Logger.log(
                    LogEvent.PatternStoreReadFailed,
                    data = mapOf(
                        "result" to "partial",
                        "reason" to "unknown_gesture_type",
                        "count" to skippedCount
                    )
                )
            }
            patterns.onEach { it.context = context }
        }

    /**
     * Retrieves a pattern by its ID from local storage.
     *
     * @param id The ID of the pattern to be retrieved.
     * @return The GesturePattern object, or null if not found or it has a gesture type this version does not know.
     */
    suspend fun getPattern(id: String): GesturePattern? =
        logFailure(LogEvent.PatternStoreReadFailed, "get_pattern_failed", null, mapOf("pattern_id" to id)) {
            dao.getPatternById(id)?.toGesturePattern()?.apply {
                this.context = this@GesturePatternStore.context
            }
        }

    suspend fun updatePatternOrder(patternId: String, newOrder: Int): Unit =
        logFailure(LogEvent.PatternStoreWriteFailed, "update_pattern_order_failed", Unit, mapOf("pattern_id" to patternId)) {
            withContext(Dispatchers.IO) {
                dao.updatePatternOrder(patternId, newOrder)
            }
        }

    suspend fun reorderPatterns(patternIds: List<String>): Unit =
        logFailure(LogEvent.PatternStoreWriteFailed, "reorder_patterns_failed", Unit, mapOf("count" to patternIds.size)) {
            withContext(Dispatchers.IO) {
                patternIds.forEachIndexed { index, id ->
                    dao.updatePatternOrder(id, index)
                }
            }
        }

    private suspend fun <T> logFailure(
        event: LogEvent,
        reason: String,
        fallback: T,
        data: Map<String, Any> = emptyMap(),
        operation: suspend () -> T
    ): T = try {
        operation()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Log.e(TAG, "Pattern store failure $reason: ${error.message}")
        Logger.log(
            event,
            data = mapOf("result" to "failure", "reason" to reason) + data,
            throwable = error
        )
        fallback
    }
}
