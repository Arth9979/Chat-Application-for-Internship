package com.example.chat.client

import com.example.chat.proto.ChatEvent
import com.google.protobuf.Timestamp
import kotlinx.coroutines.cancelAndJoin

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
                .collect { event -> describe(event)?.let { println(it) } }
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
    //not receiver.cancel()
    //cancel only requested cancellation , to receiver coroutine must run to tell the server
    receiver.cancelAndJoin() //suspends until the receiver finsishes, frees the thread so that it can run
    channel.shutdown().awaitTermination(5, TimeUnit.SECONDS) //this would have blocked the thread
    println("Bye!")
}

private fun askForName(): String {
    while (true) {
        print("Your name: ")
        val name = readlnOrNull()?.trim()
        if (!name.isNullOrEmpty()) return name
    }
}

private fun describe(event: ChatEvent): String? = when (event.eventCase) {
    ChatEvent.EventCase.MESSAGE -> format(event.message)
    ChatEvent.EventCase.USER_JOINED -> "[${time(event.userJoined.at)}] *** ${event.userJoined.username} joined the chat"
    ChatEvent.EventCase.USER_LEFT -> "[${time(event.userLeft.at)}] *** ${event.userLeft.username} left the chat"
    else -> null   // EVENT_NOT_SET, or a kind of event this client doesn't know yet
}

private fun format(message: ChatMessage): String =
    "[${time(message.sentAt)}] ${message.sender}: ${message.text}"

private fun time(ts: Timestamp): String =
    timeFormat.format(Instant.ofEpochSecond(ts.seconds, ts.nanos.toLong()))