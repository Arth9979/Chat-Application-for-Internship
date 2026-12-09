package com.example.chat.server

import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong

@Repository
class InMemoryMessageStore : MessageStore {
    //CopyOnwriteArrayList is used for many reads and few writes pattern
    private val messages = CopyOnWriteArrayList<StoredMessage>()
    private val nextId = AtomicLong(1)

    override fun save(sender: String, text: String): StoredMessage {
        val message = StoredMessage(
            id = nextId.getAndIncrement(),
            sender = sender,
            text = text,
            sentAt = Instant.now(),
        )
        messages.add(message)
        return message
    }

    override fun recent(limit: Int): List<StoredMessage> = messages.takeLast(limit)
}