package com.example.chat.server

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import org.springframework.stereotype.Component

// Fans each new message out to every connected subscriber.
@Component
class MessageBroadcaster {
    //MutableSharedFlow creates a flow that all subscribers can collect from, and since this is mutable
    //it can be emitted to
    private val _events = MutableSharedFlow<RoomEvent>(extraBufferCapacity = 256)
    // Read-only view for subscribers, since they cannot write into the flow (that is done by the server)
    val events: SharedFlow<RoomEvent> = _events.asSharedFlow() //asSharedFlow creates a read only view, still the
    //same underlying flow

    suspend fun publish(event: RoomEvent) { //suspend means that the function can stop without blocking the thread
        _events.emit(event)
    }
}