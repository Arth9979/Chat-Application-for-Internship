package com.example.chat.server

import org.springframework.data.domain.Limit
import org.springframework.stereotype.Repository
import java.time.Instant
import java.time.temporal.ChronoUnit
//this is an adapter
@Repository //we will be using MessageRepository as the storage instead of the List in case of in Mem storage
//some concrete implementation of the interface MessageRepository will be passed
class JpaMessageStore(private val repository: MessageRepository) : MessageStore {

    override fun save(sender: String, text: String): StoredMessage {
        // Postgres stores microseconds, so drop anything finer to keep live and history times identical
        val now = Instant.now().truncatedTo(ChronoUnit.MICROS)
        return repository.save(MessageEntity(sender, text, now)).toStored()
    }

    override fun recent(limit: Int): List<StoredMessage> =
        repository.findAllByOrderByIdDesc(Limit.of(limit))
            .map { it.toStored() } // It is converting the rows into StoredMessage objects, recognised by the server
            .reversed()   // newest-first from the database, oldest-first for the chat
}