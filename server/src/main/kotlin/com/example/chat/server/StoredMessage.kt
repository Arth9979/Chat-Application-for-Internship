package com.example.chat.server

import com.example.chat.proto.ChatMessage
import com.example.chat.proto.chatMessage
import com.google.protobuf.timestamp
import java.time.Instant

// The server's own model of a message. Kept separate from the generated proto class,
// so storage code doesn't depend on the grpc format.
data class StoredMessage(
    val id: Long,
    val sender: String,
    val text: String,
    val sentAt: Instant,
)

// Converting the above storedMessage data class to the proto format to be sent over grpc.
fun StoredMessage.toProto(): ChatMessage = chatMessage {
    id = this@toProto.id
    sender = this@toProto.sender
    text = this@toProto.text
    sentAt = timestamp {
        seconds = this@toProto.sentAt.epochSecond
        nanos = this@toProto.sentAt.nano
    }
}