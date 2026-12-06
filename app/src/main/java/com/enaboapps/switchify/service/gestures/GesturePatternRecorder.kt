package com.enaboapps.switchify.service.gestures

import android.content.Context
import android.util.Log
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.gestures.data.GestureData
import com.enaboapps.switchify.service.gestures.patterns.store.GesturePatternStore
import com.enaboapps.switchify.service.window.MessageSeverity
import com.enaboapps.switchify.service.window.ServiceMessageHUD
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Object responsible for recording new gesture patterns.
 *
 * This singleton maintains a list of recorded gestures and provides methods to start/stop recording
 * and save the recorded pattern to the GesturePatternStore.
 */
object GesturePatternRecorder {
    private const val TAG = "GesturePatternRecorder"

    private var isRecording = false
    private val recordedGestures = mutableListOf<GestureData>()

    /**
     * Creates a new gesture pattern store.
     * @param context The application context.
     * @return The new gesture pattern store.
     */
    private fun createGesturePatternStore(context: Context): GesturePatternStore {
        return GesturePatternStore(context)
    }

    /**
     * Starts recording a new gesture pattern.
     * Clears any previously recorded gestures.
     */
    fun startRecording(context: Context) {
        if (isRecording) {
            Log.w(TAG, "Recording already in progress")
            return
        }

        recordedGestures.clear()
        isRecording = true

        ServiceMessageHUD.instance.showMessage(
            R.string.started_recording,
            ServiceMessageHUD.MessageType.DISAPPEARING,
            severity = MessageSeverity.Info
        )

        Log.i(TAG, "Started recording new gesture pattern")
    }

    /**
     * Saves the current recording.
     *
     * @param scope The service scope the save runs in, so it is cancelled when the service stops.
     */
    fun saveRecording(context: Context, scope: CoroutineScope) {
        if (!isRecording) {
            Log.w(TAG, "No recording in progress")
            return
        }

        isRecording = false

        if (recordedGestures.isEmpty()) {
            Log.w(TAG, "No gestures recorded")
            return
        }

        val gestures = recordedGestures.toList()
        recordedGestures.clear()

        scope.launch {
            val store = createGesturePatternStore(context)

            val name = gestures.joinToString(separator = ", ") { it.gestureType.name }
            val patternId = store.addPattern(name, gestures)
            if (patternId == null) {
                ServiceMessageHUD.instance.showMessage(
                    R.string.save_gesture_pattern_failed,
                    ServiceMessageHUD.MessageType.DISAPPEARING,
                    severity = MessageSeverity.Error
                )
                return@launch
            }
            Log.i(TAG, "Saved gesture pattern with ID: $patternId")

            ServiceMessageHUD.instance.showMessage(
                R.string.saved_gesture_pattern,
                ServiceMessageHUD.MessageType.DISAPPEARING,
                severity = MessageSeverity.Success
            )
        }
    }

    /**
     * Cancels the current recording.
     */
    fun cancelRecording() {
        if (isRecording) {
            recordedGestures.clear()
            isRecording = false
            ServiceMessageHUD.instance.showMessage(
                R.string.recording_canceled,
                ServiceMessageHUD.MessageType.DISAPPEARING,
                severity = MessageSeverity.Warning
            )
        }
    }

    /**
     * Adds a gesture to the current recording.
     *
     * @param gesture The gesture data to add
     * @param context The application context
     * @param scope The service scope a full recording is saved in
     * @return true if the gesture was added, false if not recording
     */
    fun addGesture(gesture: GestureData, context: Context, scope: CoroutineScope): Boolean {
        if (!isRecording) {
            Log.w(TAG, "Cannot add gesture: not recording")
            return false
        }

        recordedGestures.add(gesture)
        if (recordedGestures.size == 10) {
            saveRecording(context, scope)
        }
        Log.d(TAG, "Added gesture to recording, total gestures: ${recordedGestures.size}")
        return true
    }

    /**
     * Checks if recording is currently in progress.
     *
     * @return true if recording, false otherwise
     */
    fun isRecording(): Boolean = isRecording

    /**
     * Gets the number of gestures recorded so far.
     *
     * @return The count of recorded gestures
     */
    fun getRecordedGestureCount(): Int = recordedGestures.size

    /**
     * Clears the current recording without saving.
     */
    fun clearRecording() {
        recordedGestures.clear()
        Log.i(TAG, "Cleared recorded gestures")
    }
}
