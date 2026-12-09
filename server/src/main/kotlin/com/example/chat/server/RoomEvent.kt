package com.example.chat.server

import com.example.chat.proto.ChatEvent
import com.example.chat.proto.chatEvent
import com.example.chat.proto.userJoined
import com.example.chat.proto.userLeft
import com.google.protobuf.Timestamp
import com.google.protobuf.timestamp
import java.time.Instant

// Everything that can happen in the room.
sealed interface RoomEvent {
    data class Message(val message: StoredMessage) : RoomEvent
    data class Joined(val username: String, val at: Instant = Instant.now()) : RoomEvent
    data class Left(val username: String, val at: Instant = Instant.now()) : RoomEvent
}

fun RoomEvent.toProto(): ChatEvent = when (this) {
    is RoomEvent.Message -> chatEvent { message = this@toProto.message.toProto() }
    is RoomEvent.Joined -> chatEvent {
        userJoined = userJoined {
            username = this@toProto.username
            at = this@toProto.at.toTimestamp()
        }
    }
    is RoomEvent.Left -> chatEvent {
        userLeft = userLeft {
            username = this@toProto.username
            at = this@toProto.at.toTimestamp()
        }
    }
}

fun Instant.toTimestamp(): Timestamp = timestamp {
    seconds = this@toTimestamp.epochSecond
    nanos = this@toTimestamp.nano
}