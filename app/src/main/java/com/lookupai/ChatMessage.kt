package com.lookupai

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val sources: List<WebSource> = emptyList(),
    val createdAt: Long = 0L
)
