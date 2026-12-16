package com.example.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class VaultServiceEvent {
    data object SessionAutoExpired : VaultServiceEvent()
    data class AppBlocked(val packageName: String, val appLabel: String) : VaultServiceEvent()
    data object RequestOwnerUnlock : VaultServiceEvent()
}

/**
 * In-process reactive bus connecting VaultWatchdogService with MainActivity / ViewModel.
 */
object VaultServiceBus {
    private val _events = MutableSharedFlow<VaultServiceEvent>(extraBufferCapacity = 16)
    val events: SharedFlow<VaultServiceEvent> = _events.asSharedFlow()

    fun emit(event: VaultServiceEvent) {
        _events.tryEmit(event)
    }
}
