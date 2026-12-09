
package com.example.chat.server

import com.example.chat.proto.ChatMessage
import com.example.chat.proto.ChatServiceGrpcKt
import com.example.chat.proto.SendMessageRequest
import com.example.chat.proto.SubscribeRequest
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class ChatGrpcService(
    private val store: MessageStore,
    private val broadcaster: MessageBroadcaster,
) : ChatServiceGrpcKt.ChatServiceCoroutineImplBase() {

    private val log = LoggerFactory.getLogger(ChatGrpcService::class.java)

    // Makes "save + publish" one step, so messages are published in id order.
    private val sendLock = Mutex()

    override suspend fun sendMessage(request: SendMessageRequest): ChatMessage {
        val sender = request.sender.trim()
        val text = request.text.trim()

        if (sender.isEmpty()) throw invalid("sender must not be empty")
        if (text.isEmpty()) throw invalid("text must not be empty")
        if (text.length > MAX_TEXT_LENGTH) throw invalid("text must be at most $MAX_TEXT_LENGTH characters")

        val saved = sendLock.withLock {
            val message = withContext(Dispatchers.IO) { store.save(sender, text) }
            broadcaster.publish(message)
            message
        }
        log.info("Message {} from {}", saved.id, saved.sender)
        return saved.toProto()
    }

    override fun subscribe(request: SubscribeRequest): Flow<ChatMessage> {
        val username = request.username.ifBlank { "anonymous" }
        val limit = if (request.historyLimit > 0) request.historyLimit else DEFAULT_HISTORY

        return flow {
            var lastSentId = 0L
            broadcaster.messages
                .onSubscription {
                    // Runs only once we are already listening, so nothing sent from now on can be missed.
                    val history = withContext(Dispatchers.IO) { store.recent(limit) }
                    history.forEach { emit(it) }
                }
                .collect { message ->
                    // A message can arrive both in history and live; send it only once.
                    if (message.id > lastSentId) {
                        lastSentId = message.id
                        emit(message.toProto())
                    }
                }
        }
            .onStart { log.info("{} subscribed", username) }
            .onCompletion { log.info("{} disconnected", username) }
    }

    private fun invalid(description: String) =
        StatusException(Status.INVALID_ARGUMENT.withDescription(description))

    companion object {
        const val DEFAULT_HISTORY = 20
        const val MAX_TEXT_LENGTH = 1000
    }
}
