package com.example.chat.server

import com.example.chat.proto.ChatEvent
import com.example.chat.proto.sendMessageRequest
import com.example.chat.proto.subscribeRequest
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ChatGrpcServiceTest {

    private val service = ChatGrpcService(InMemoryMessageStore(), MessageBroadcaster())

    private suspend fun send(sender: String, text: String) =
        service.sendMessage(sendMessageRequest { this.sender = sender; this.text = text })

    @Test
    fun `send returns the saved message with id and timestamp`() = runBlocking {
        val saved = send("alice", "  hello  ")
        assertEquals(1L, saved.id)
        assertEquals("hello", saved.text)
        assert(saved.sentAt.seconds > 0)
    }

    @Test
    fun `empty text is rejected`() = runBlocking {
        val e = assertFailsWith<StatusException> { send("alice", "   ") }
        assertEquals(Status.Code.INVALID_ARGUMENT, e.status.code)
    }

    @Test
    fun `subscriber gets history first, then live messages`() = runBlocking {
        send("alice", "one")
        send("bob", "two")

        val received = mutableListOf<ChatEvent>()
        val job = launch {
            service.subscribe(subscribeRequest { username = "carol" }).take(4).toList(received)
        }
        delay(200)             // let the subscription start
        send("alice", "three") // a live message

        withTimeout(2000) { job.join() }
        val described = received.map { event ->
            when (event.eventCase) {
                ChatEvent.EventCase.MESSAGE -> event.message.text
                ChatEvent.EventCase.USER_JOINED -> "joined:${event.userJoined.username}"
                else -> "other"
            }
        }
        assertEquals(listOf("one", "two", "joined:carol", "three"), described)
    }
}