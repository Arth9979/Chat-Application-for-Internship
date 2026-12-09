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
    private val _messages = MutableSharedFlow<StoredMessage>(extraBufferCapacity = 256)

    // Read-only view for subscribers, since they cannot write into the flow (that is done by the server)
    val messages: SharedFlow<StoredMessage> = _messages.asSharedFlow() //asSharedFlow creates a read only copy

    suspend fun publish(message: StoredMessage) { //suspend means that the function can stop without blocking the thread
        _messages.emit(message)
    }
}