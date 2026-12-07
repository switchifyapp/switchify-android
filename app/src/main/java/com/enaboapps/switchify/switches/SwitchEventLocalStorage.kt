package com.enaboapps.switchify.switches

import android.content.Context
import com.enaboapps.switchify.switches.profiles.SwitchProfileRepository

class SwitchEventLocalStorage {
    suspend fun loadFromFile(context: Context): Set<SwitchEvent> {
        val repository = SwitchProfileRepository.getInstance(context)
        repository.initialize()
        return repository.events().toSet()
    }
}
