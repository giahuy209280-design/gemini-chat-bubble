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

class GeminiException(
    val httpCode: Int,
    val apiStatus: String?,
    val rawMessage: String,
    val modelName: String? = null
) : Exception(rawMessage)

/**
 * Lightweight OkHttp client for calling the Gemini v1beta REST API directly from the device.
 */
class GeminiClient {

    suspend fun generate(
        apiKey: String,
        model: String,
        systemPrompt: String,
        history: List<ChatTurn>
    ): String {
        val modelName = normalizeModelName(model)
        val endpoint = buildGenerateContentUrl(modelName, apiKey)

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
            .post(payload.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        // TODO: Add streaming support via streamGenerateContent (SSE) in Phase 4.
        return executeCancellable(request, modelName) { responseBody ->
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
                throw GeminiException(0, blockReason, "BLOCKED:$blockReason", modelName)
            }
            throw GeminiException(0, null, "EMPTY", modelName)
        }
    }

    /**
     * Verifies both the API key and that [model] actively supports `generateContent`
     * using the exact same POST endpoint used by chat messages.
     */
    suspend fun verify(apiKey: String, model: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val modelName = normalizeModelName(model)
            val endpoint = buildGenerateContentUrl(modelName, apiKey)
            val pingPayload = JSONObject().put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", "Hi")))
                    }
                )
            ).toString()

            val request = Request.Builder()
                .url(endpoint)
                .post(pingPayload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            executeCancellable(request, modelName) { modelName }
        }
    }

    private suspend fun <T> executeCancellable(
        request: Request,
        modelName: String,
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
                        var apiStatus: String? = null
                        var apiMessage: String? = null
                        runCatching {
                            val errObj = JSONObject(rawBody).optJSONObject("error")
                            apiStatus = errObj?.optString("status", "")?.takeIf { it.isNotBlank() }
                            apiMessage = errObj?.optString("message", "")?.takeIf { it.isNotBlank() }
                        }
                        val finalMessage = apiMessage ?: rawBody.take(240).ifBlank { "HTTP ${res.code}" }
                        if (cont.isActive) {
                            cont.resumeWithException(
                                GeminiException(
                                    httpCode = res.code,
                                    apiStatus = apiStatus,
                                    rawMessage = finalMessage,
                                    modelName = modelName
                                )
                            )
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
            "gemini-2.5-pro",
            "gemini-2.0-flash"
        )
        private const val MAX_HISTORY_TURNS = 20
        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val HOST_PREFIX_REGEX = Regex("^https?://[^/]+/", RegexOption.IGNORE_CASE)
        private val VERSION_PREFIX_REGEX = Regex("^/?(?:v1beta|v1)/", RegexOption.IGNORE_CASE)
        private val MODELS_PREFIX_REGEX = Regex("^(?:models/)+", RegexOption.IGNORE_CASE)
        private val SUFFIX_REGEX = Regex("[:/?#].*$")

        /**
         * Strips accidental `models/`, `v1/`, `v1beta/` prefixes or `:generateContent` suffixes
         * so the final URL never contains `models/models/` or `v1/`.
         */
        fun normalizeModelName(rawModel: String?): String {
            var cleaned = rawModel.orEmpty().trim()
            cleaned = cleaned.replace(HOST_PREFIX_REGEX, "")
            cleaned = cleaned.replace(VERSION_PREFIX_REGEX, "")
            cleaned = cleaned.replace(MODELS_PREFIX_REGEX, "")
            cleaned = cleaned.replace(SUFFIX_REGEX, "").trim()
            if (cleaned.isEmpty() || cleaned == "gemini-flash-latest") {
                return DEFAULT_MODEL
            }
            return cleaned
        }

        fun buildGenerateContentUrl(rawModel: String, apiKey: String): String {
            val modelName = normalizeModelName(rawModel)
            val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
            return "$BASE_URL/models/$modelName:generateContent?key=$encodedKey"
        }

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(75, TimeUnit.SECONDS)
                .build()
        }
    }
}
