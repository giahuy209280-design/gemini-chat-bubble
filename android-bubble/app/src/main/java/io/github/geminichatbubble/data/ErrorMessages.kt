package io.github.geminichatbubble.data

import android.content.Context
import io.github.geminichatbubble.R
import kotlinx.coroutines.CancellationException
import java.io.IOException

/**
 * Maps Gemini / network exceptions to concise user-facing messages followed by
 * raw HTTP status and API error details for straightforward debugging.
 */
object ErrorMessages {

    private val KEY_QUERY_REGEX = Regex("([?&]key=)[^&\\s]+", RegexOption.IGNORE_CASE)

    private fun redactSecret(text: String): String {
        return text.replace(KEY_QUERY_REGEX, "$1***")
    }

    fun friendlyError(context: Context, error: Throwable): String {
        return when (error) {
            is CancellationException -> context.getString(R.string.err_stopped)

            is IOException -> {
                val main = context.getString(R.string.err_network)
                val raw = redactSecret("${error.javaClass.simpleName}: ${error.message.orEmpty()}").trim()
                "$main\n\n${context.getString(R.string.err_raw_detail, raw)}"
            }

            is GeminiException -> {
                val main = when {
                    error.httpCode == 403 ||
                        (error.httpCode == 400 && error.rawMessage.contains("API key not valid", ignoreCase = true)) ->
                        context.getString(R.string.err_invalid_key)

                    error.httpCode == 404 ->
                        context.getString(
                            R.string.err_model_not_found,
                            error.modelName ?: GeminiClient.DEFAULT_MODEL
                        )

                    error.httpCode == 429 ->
                        context.getString(R.string.err_quota)

                    error.rawMessage.startsWith("BLOCKED:") -> {
                        val reason = error.rawMessage.removePrefix("BLOCKED:")
                        return context.getString(R.string.err_blocked, reason)
                    }

                    error.rawMessage == "EMPTY" ->
                        return context.getString(R.string.err_empty)

                    else -> redactSecret(error.rawMessage)
                }

                if (error.httpCode > 0) {
                    val statusLabel = if (!error.apiStatus.isNullOrBlank()) {
                        "HTTP ${error.httpCode} (${error.apiStatus})"
                    } else {
                        "HTTP ${error.httpCode}"
                    }
                    val detailBody = redactSecret(error.rawMessage)
                    val combinedRaw = if (detailBody.isNotBlank() && detailBody != statusLabel) {
                        "$statusLabel: $detailBody"
                    } else {
                        statusLabel
                    }
                    "$main\n\n${context.getString(R.string.err_raw_detail, combinedRaw)}"
                } else {
                    main
                }
            }

            else -> redactSecret(error.message ?: context.getString(R.string.err_empty))
        }
    }
}
