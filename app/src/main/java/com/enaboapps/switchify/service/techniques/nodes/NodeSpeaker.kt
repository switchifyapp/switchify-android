package com.enaboapps.switchify.service.techniques.nodes

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.enaboapps.switchify.R
import com.enaboapps.switchify.service.scanning.ScanNodeInterface
import java.util.Locale
import java.util.UUID

/**
 * This object is responsible for speaking the node information.
 * It uses the Android TTS (Text-to-Speech) API to speak the node information.
 * Provides configuration options and callbacks for TTS events.
 */
object NodeSpeaker {
    private var tts: TextToSpeech? = null
    private var appContext: Context? = null
    private var engineGeneration = 0
    private var isInitialized = false
    private var defaultPitch = 1.0f
    private var defaultSpeechRate = 1.0f
    private var onSpeakCompleteListener: ((String) -> Unit)? = null
    private var onErrorListener: ((String, Int) -> Unit)? = null

    /**
     * Creates the TTS engine with default configuration. The engine is reused
     * until [shutdown] releases it, so each scan start does not create another one.
     *
     * @param context The context to use for initializing the TTS object.
     */
    fun init(context: Context) {
        if (tts != null) return
        appContext = context.applicationContext
        val generation = engineGeneration
        tts = TextToSpeech(context.applicationContext) { status ->
            // A shutdown before the engine finished starting leaves this callback stale.
            if (generation != engineGeneration) return@TextToSpeech
            isInitialized = status == TextToSpeech.SUCCESS
            if (isInitialized) configureTTS()
        }
    }

    /**
     * Configures the TTS engine with default settings and utterance progress listener.
     */
    private fun configureTTS() {
        tts?.apply {
            language = Locale.getDefault()
            setPitch(defaultPitch)
            setSpeechRate(defaultSpeechRate)

            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String) {
                    // Called when TTS starts speaking
                }

                override fun onDone(utteranceId: String) {
                    onSpeakCompleteListener?.invoke(utteranceId)
                }

                override fun onError(utteranceId: String, errorCode: Int) {
                    onErrorListener?.invoke(utteranceId, errorCode)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String) {
                    onErrorListener?.invoke(utteranceId, -1)
                }
            })
        }
    }

    /**
     * Speaks the node information with specified parameters.
     *
     * @param node The node to speak.
     * @param queueMode The queue mode to use (QUEUE_FLUSH or QUEUE_ADD).
     * @param onComplete Callback triggered when speaking is complete.
     * @return The utterance ID if speaking was initiated, null otherwise.
     */
    fun speakNode(
        node: ScanNodeInterface,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
        onComplete: ((String) -> Unit)? = null
    ): String? {
        if (!isInitialized) return null

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        onComplete?.let { callback ->
            onSpeakCompleteListener = callback
        }

        tts?.speak(node.getContentDescription(), queueMode, params, utteranceId)

        return utteranceId
    }

    /**
     * Speaks a row or group of nodes with specified parameters.
     * Announces the first node and number of nodes in the group.
     *
     * @param nodes The list of nodes to speak.
     * @param isGroup Whether the nodes are part of a group.
     * @param queueMode The queue mode to use (QUEUE_FLUSH or QUEUE_ADD).
     * @param onComplete Callback triggered when speaking is complete.
     * @return The utterance ID if speaking was initiated, null otherwise.
     */
    fun speakNodes(
        nodes: List<ScanNodeInterface>,
        isGroup: Boolean,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH,
        onComplete: ((String) -> Unit)? = null
    ) {
        if (!isInitialized || nodes.isEmpty()) return

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        onComplete?.let { callback ->
            onSpeakCompleteListener = callback
        }

        val resources = appContext?.resources ?: return
        val announcement = if (isGroup) R.plurals.speech_group_of_items else R.plurals.speech_row_of_items
        val spokenText = resources.getQuantityString(
            announcement,
            nodes.size,
            nodes.size,
            nodes.first().getContentDescription()
        )

        tts?.speak(spokenText, queueMode, params, utteranceId)
    }

    /**
     * Speaks plain text, such as a service message, with the same voice
     * settings as node announcements.
     *
     * @param text The text to speak.
     * @param queueMode The queue mode to use (QUEUE_FLUSH or QUEUE_ADD).
     * @return The utterance ID if speaking was initiated, null otherwise.
     */
    fun speakText(
        text: String,
        queueMode: Int = TextToSpeech.QUEUE_FLUSH
    ): String? {
        if (!isInitialized || text.isBlank()) {
            return null
        }

        val utteranceId = UUID.randomUUID().toString()
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        tts?.speak(text, queueMode, params, utteranceId)
        return utteranceId
    }

    /**
     * Stops speaking immediately.
     */
    fun stopSpeaking() {
        if (isInitialized) tts?.stop()
    }

    /**
     * Updates the TTS configuration settings.
     *
     * @param pitch The pitch to use for speaking (0.5 to 2.0).
     * @param speechRate The speech rate to use (0.5 to 2.0).
     */
    fun updateConfiguration(
        pitch: Float = defaultPitch,
        speechRate: Float = defaultSpeechRate
    ) {
        defaultPitch = pitch.coerceIn(0.5f, 2.0f)
        defaultSpeechRate = speechRate.coerceIn(0.5f, 2.0f)

        if (isInitialized) {
            configureTTS()
        }
    }

    /**
     * Sets the error listener for TTS operations.
     *
     * @param listener The listener to call when an error occurs.
     */
    fun setOnErrorListener(listener: (utteranceId: String, errorCode: Int) -> Unit) {
        onErrorListener = listener
    }

    /**
     * Releases TTS resources. Should be called when TTS is no longer needed.
     */
    fun shutdown() {
        tts?.apply {
            stop()
            shutdown()
        }
        tts = null
        appContext = null
        engineGeneration++
        isInitialized = false
        onSpeakCompleteListener = null
        onErrorListener = null
    }
}