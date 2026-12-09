package com.example.chat.server

//This is a Dependency Injection , this interface could be implemented using in mem
//version and the Postgres version, first I will build in mem then swap it out for
//postgres version
interface MessageStore {
    fun save(sender: String, text: String): StoredMessage
    fun recent(limit: Int): List<StoredMessage>
}