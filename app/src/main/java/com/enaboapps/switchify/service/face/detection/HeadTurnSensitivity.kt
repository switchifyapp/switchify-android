package com.enaboapps.switchify.service.face.detection

/** Converts a head-turn sensitivity level (1 most sensitive, 10 least) to a rotation threshold. */
internal object HeadTurnSensitivity {
    /** No screen sets the head-turn sensitivity yet, so every head turn uses this level. */
    const val DEFAULT_LEVEL = 4

    private val thresholdDegreesByLevel =
        floatArrayOf(5f, 8f, 12f, 15f, 18f, 22f, 25f, 28f, 32f, 35f)

    /** Degrees the head must turn past centre before a turn at [level] counts. */
    fun thresholdDegrees(level: Int): Float =
        thresholdDegreesByLevel[level.coerceIn(1, thresholdDegreesByLevel.size) - 1]
}
