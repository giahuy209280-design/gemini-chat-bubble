package io.github.geminichatbubble.data

/**
 * Single conversation message sent to Gemini (`role` is `"user"` or `"model"`).
 */
data class ChatTurn(
    val role: String,
    val text: String
)
