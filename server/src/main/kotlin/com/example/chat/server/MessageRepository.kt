package com.example.chat.server

import org.springframework.data.domain.Limit
import org.springframework.data.jpa.repository.JpaRepository

//spring will generate a bean for this even though it does not have an annotation
//this is because it extends Spring Data's Repository interface
interface MessageRepository : JpaRepository<MessageEntity, Long> { // gives a lot of methods by default
    // Spring writes the SQL from the method name: newest first, at most `limit` rows.
    fun findAllByOrderByIdDesc(limit: Limit): List<MessageEntity>
}