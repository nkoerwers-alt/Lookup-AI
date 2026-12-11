package com.lookupai

data class ChatMessage(
    val text: String,
    val isUser: Boolean,
    val imageDataUrl: String? = null
)