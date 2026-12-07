package com.enaboapps.switchify.service.face.processing

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.enaboapps.switchify.utils.LogEvent
import com.enaboapps.switchify.utils.Logger
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult

/**
 * Manages MediaPipe face landmarker loading and processing.
 *
 * The model is loaded at most once. A failed load is not retried, because the
 * causes (a missing or corrupt model asset, an unsupported device) do not change
 * from one frame to the next and every attempt is expensive.
 */
class MediaPipeManager(
    private val createFaceLandmarker: () -> FaceLandmarker,
    private val onLoadFailed: (Exception) -> Unit
) {
    private sealed interface LandmarkerState {
        data object NotLoaded : LandmarkerState
        data class Loaded(val landmarker: FaceLandmarker) : LandmarkerState
        data object LoadFailed : LandmarkerState
    }

    private var state: LandmarkerState = LandmarkerState.NotLoaded

    companion object {
        private const val TAG = "MediaPipeManager"
        private const val MODEL_ASSET_PATH = "face_landmarker.task"

        fun forContext(context: Context): MediaPipeManager = MediaPipeManager(
            createFaceLandmarker = { createVideoFaceLandmarker(context) },
            onLoadFailed = { e ->
                Log.e(TAG, "Failed to load face landmarker", e)
                Logger.log(
                    LogEvent.CameraStartFailed,
                    data = mapOf(
                        "result" to "failure",
                        "reason" to "face_landmarker_load_failed"
                    ),
                    throwable = e
                )
            }
        )

        private fun createVideoFaceLandmarker(context: Context): FaceLandmarker {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(MODEL_ASSET_PATH)
                .build()

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setOutputFaceBlendshapes(true)
                .setOutputFacialTransformationMatrixes(true)
                .setRunningMode(RunningMode.VIDEO)
                .setNumFaces(1)
                .build()

            return FaceLandmarker.createFromOptions(context, options)
        }
    }

    fun ensureFaceLandmarker(): Boolean {
        if (state == LandmarkerState.NotLoaded) {
            state = loadFaceLandmarker()
        }
        return state is LandmarkerState.Loaded
    }

    private fun loadFaceLandmarker(): LandmarkerState = try {
        LandmarkerState.Loaded(createFaceLandmarker())
    } catch (e: Exception) {
        onLoadFailed(e)
        LandmarkerState.LoadFailed
    }

    fun detectForVideo(bitmap: Bitmap, timestampMs: Long): FaceLandmarkerResult? {
        val landmarker = (state as? LandmarkerState.Loaded)?.landmarker ?: return null
        return try {
            val mpImage = BitmapImageBuilder(bitmap).build()
            landmarker.detectForVideo(mpImage, timestampMs)
        } catch (e: Exception) {
            Log.e(TAG, "Error in face detection", e)
            null
        }
    }

    fun close() {
        (state as? LandmarkerState.Loaded)?.landmarker?.close()
        state = LandmarkerState.NotLoaded
    }
}
