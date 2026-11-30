package io.github.geminichatbubble.data

import android.content.Context
import io.github.geminichatbubble.R
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Maps Gemini / network exceptions to concise user-facing error messages.
 */
object ErrorMessages {
    fun friendlyError(context: Context, error: Throwable): String {
        return when (error) {
            is CancellationException -> context.getString(R.string.err_stopped)
            is IOException -> context.getString(R.string.err_network)
            is GeminiException -> when {
                error.httpCode == 403 ||
                    (error.httpCode == 400 && error.message.orEmpty().contains("API key not valid", ignoreCase = true)) ->
                    context.getString(R.string.err_invalid_key)
                error.httpCode == 404 -> context.getString(R.string.err_model_not_found)
                error.httpCode == 429 -> context.getString(R.string.err_quota)
                error.message.orEmpty().startsWith("BLOCKED:") -> {
                    val reason = error.message.orEmpty().removePrefix("BLOCKED:")
                    context.getString(R.string.err_blocked, reason)
                }
                error.message == "EMPTY" -> context.getString(R.string.err_empty)
                else -> error.message ?: context.getString(R.string.err_empty)
            }
            else -> error.message ?: context.getString(R.string.err_empty)
        }
    }
}
