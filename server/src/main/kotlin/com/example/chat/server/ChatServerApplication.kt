package com.example.chat.server

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import java.util.TimeZone

@SpringBootApplication
class ChatServerApplication

fun main(args: Array<String>) {
    // Run the server in UTC. The Postgres driver sends the JVM's time zone to the database,
    // and Postgres rejects old zone names like "Asia/Calcutta".
    TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    runApplication<ChatServerApplication>(*args)
}