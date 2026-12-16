package com.example.elderlydialer.data.contacts

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactsRefreshBus @Inject constructor() {

    private val _refreshEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val refreshEvents: SharedFlow<Unit> = _refreshEvents

    fun requestRefresh() {
        _refreshEvents.tryEmit(Unit)
    }
}