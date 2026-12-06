package com.enaboapps.switchify.service.gestures.patterns.store

import androidx.room.Embedded
import androidx.room.Relation
import com.enaboapps.switchify.service.gestures.patterns.model.GesturePattern

data class GesturePatternWithGestures(
    @Embedded val pattern: GesturePatternEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "patternId"
    )
    val gestures: List<GestureDataEntity>
) {
    /** Returns null when a gesture has a type this version does not know, since playing part of a pattern would be wrong. */
    fun toGesturePattern(): GesturePattern? {
        val gestureData = gestures.map { it.toGestureData() ?: return null }
        return pattern.toGesturePattern(gestureData)
    }
}
