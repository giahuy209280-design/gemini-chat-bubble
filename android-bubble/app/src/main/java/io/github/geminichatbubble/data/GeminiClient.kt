package io.github.geminichatbubble.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class GeminiException(val httpCode: Int, message: String) : Exception(message)

/**
 * Lightweight OkHttp client for calling the Gemini REST API directly from the device.
 */
class GeminiClient {

    suspend fun generate(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatTurn>
    ): String {
        val encodedModel = URLEncoder.encode(model.trim().ifEmpty { DEFAULT_MODEL }, "UTF-8")
        val endpoint = "$BASE_URL/models/$encodedModel:generateContent"

        val payload = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemPrompt))
                )
            )
            val contentsArray = JSONArray()
            history.takeLast(MAX_HISTORY_TURNS).forEach { turn ->
                contentsArray.put(
                    JSONObject().apply {
                        put("role", turn.role)
                        put("parts", JSONArray().put(JSONObject().put("text", turn.text)))
                    }
                )
            }
            put("contents", contentsArray)
            put("generationConfig", JSONObject().put("temperature", 0.7))
        }.toString()

        val request = Request.Builder()
            .url(endpoint)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        // TODO: Add streaming support via streamGenerateContent (SSE) in Phase 4.
        return executeCancellable(request) { responseBody ->
            val root = JSONObject(responseBody)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val parts = firstCandidate?.optJSONObject("content")?.optJSONArray("parts")

            val builder = StringBuilder()
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val part = parts.optJSONObject(i) ?: continue
                    if (part.optBoolean("thought", false)) continue
                    val partText = part.optString("text", "")
                    if (partText.isNotEmpty()) {
                        builder.append(partText)
                    }
                }
            }

            val result = builder.toString().trim()
            if (result.isNotEmpty()) {
                return@executeCancellable result
            }

            val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason", "")
                ?.takeIf { it.isNotBlank() }
                ?: firstCandidate?.optString("finishReason", "")
                    ?.takeIf { it.isNotBlank() && it != "STOP" }

            if (blockReason != null) {
                throw GeminiException(0, "BLOCKED:$blockReason")
            }
            throw GeminiException(0, "EMPTY")
        }
    }

    suspend fun verify(apiKey: String, model: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedModel = URLEncoder.encode(model.trim().ifEmpty { DEFAULT_MODEL }, "UTF-8")
            val request = Request.Builder()
                .url("$BASE_URL/models/$encodedModel")
                .addHeader("x-goog-api-key", apiKey)
                .get()
                .build()

            executeCancellable(request) { Unit }
        }
    }

    private suspend fun <T> executeCancellable(
        request: Request,
        onSuccess: (String) -> T
    ): T = suspendCancellableCoroutine { cont ->
        val call = httpClient.newCall(request)
        cont.invokeOnCancellation { call.cancel() }

        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) {
                if (cont.isActive) {
                    cont.resumeWithException(e)
                }
            }

            override fun onResponse(call: Call, response: Response) {
                response.use { res ->
                    val rawBody = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val apiMessage = runCatching {
                            JSONObject(rawBody).optJSONObject("error")?.optString("message", "")
                        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "HTTP ${res.code}"
                        if (cont.isActive) {
                            cont.resumeWithException(GeminiException(res.code, apiMessage))
                        }
                        return
                    }

                    runCatching { onSuccess(rawBody) }
                        .onSuccess { value ->
                            if (cont.isActive) cont.resume(value)
                        }
                        .onFailure { err ->
                            if (cont.isActive) cont.resumeWithException(err)
                        }
                }
            }
        })
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-2.5-flash"
        val PRESET_MODELS = listOf(
            "gemini-2.5-flash",
            "gemini-2.5-flash-lite",
            "gemini-2.5-pro",
            "gemini-flash-latest"
        )
        private const val MAX_HISTORY_TURNS = 20
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(75, TimeUnit.SECONDS)
                .build()
        }
    }
}
