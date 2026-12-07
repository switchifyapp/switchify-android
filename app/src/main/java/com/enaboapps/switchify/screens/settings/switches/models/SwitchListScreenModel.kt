package com.enaboapps.switchify.screens.settings.switches.models

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enaboapps.switchify.service.core.ServiceBridge
import com.enaboapps.switchify.switches.SwitchEvent
import com.enaboapps.switchify.switches.SwitchEventKind
import com.enaboapps.switchify.switches.SwitchEventStore
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/** Lists the switches of one type ([switchEventKind]) in a switch profile. */
class SwitchListScreenModel(private val switchEventKind: SwitchEventKind) : ViewModel() {
    private val store = SwitchEventStore.getInstance()
    private val _switches = MutableStateFlow<List<SwitchEvent>>(emptyList())
    val switches: StateFlow<List<SwitchEvent>> = _switches.asStateFlow()

    private var observeJob: Job? = null

    fun observe(context: Context, profileId: String) {
        val appContext = context.applicationContext
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            launch {
                store.initializeAsync(appContext)
                refresh(profileId)
            }
            ServiceBridge.serviceEvents
                .filter {
                    it is ServiceBridge.ServiceEvent.SwitchEventsUpdated ||
                        it is ServiceBridge.ServiceEvent.SwitchProfilesUpdated
                }
                .collect { refresh(profileId) }
        }
    }

    private fun refresh(profileId: String) {
        _switches.value = store.getSwitchEvents(profileId).filter { it.kind == switchEventKind }
    }
}
