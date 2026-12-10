package com.example.chat.server

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

//kotlin classes are final by default allOpen marked in the build.gradle.kts

// One row of the "messages" table.
@Entity
@Table(name = "messages")
class MessageEntity(
    @Column(nullable = false)
    var sender: String,

    @Column(nullable = false, length = 1000)  //same as the server's MAX_TEXT_LENGTH
    var text: String,

    @Column(nullable = false)
    var sentAt: Instant,

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,
)

fun MessageEntity.toStored() = StoredMessage(
    id = checkNotNull(id) { "message has not been saved yet" },
    sender = sender,
    text = text,
    sentAt = sentAt,
)