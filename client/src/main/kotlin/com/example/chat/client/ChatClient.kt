package com.example.chat.client

import com.example.chat.proto.ChatMessage
import com.example.chat.proto.ChatServiceGrpcKt
import com.example.chat.proto.sendMessageRequest
import com.example.chat.proto.subscribeRequest
import io.grpc.ManagedChannelBuilder
import io.grpc.Status
import io.grpc.StatusException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())

fun main(args: Array<String>): Unit = runBlocking { //launching a  blocking co-routine
    val username = args.getOrNull(0) ?: askForName()
    val host = args.getOrNull(1) ?: "localhost"
    val port = args.getOrNull(2)?.toIntOrNull() ?: 9090

    val channel = ManagedChannelBuilder.forAddress(host, port)
        .usePlaintext()
        .build()
    val stub = ChatServiceGrpcKt.ChatServiceCoroutineStub(channel)

    println("Connected to $host:$port as $username. Type a message and press Enter. /quit to exit.")

    // Job 1 (background): print every message the server streams to us
    val receiver = launch {
        try {
            stub.subscribe(subscribeRequest { this.username = username })
                .collect { println(format(it)) }
        } catch (e: StatusException) {
            println("Disconnected from server: ${e.status.code}")
        }
    }

    // Job 2 (here): read what the user types and send it
    while (true) {
        //running the reciever on the IO thread instead of the default pool helps towards non blocking
        //you are still able to get new messages into the chat window while you are typing
        val line = withContext(Dispatchers.IO) { readlnOrNull() } ?: break   // null = input closed
        val text = line.trim()
        if (text == "/quit") break
        if (text.isEmpty()) continue

        try {
            stub.sendMessage(sendMessageRequest {
                sender = username
                this.text = text
            })
        } catch (e: StatusException) {
            if (e.status.code == Status.Code.UNAVAILABLE) {
                println("Server unavailable. Is it running?")
            } else {
                println("Not sent: ${e.status.description}")
            }
        }
    }

    receiver.cancel()
    channel.shutdown().awaitTermination(5, TimeUnit.SECONDS)
    println("Bye!")
}

private fun askForName(): String {
    while (true) {
        print("Your name: ")
        val name = readlnOrNull()?.trim()
        if (!name.isNullOrEmpty()) return name
    }
}

private fun format(message: ChatMessage): String {
    val sentAt = Instant.ofEpochSecond(message.sentAt.seconds, message.sentAt.nanos.toLong())
    return "[${timeFormat.format(sentAt)}] ${message.sender}: ${message.text}"
}