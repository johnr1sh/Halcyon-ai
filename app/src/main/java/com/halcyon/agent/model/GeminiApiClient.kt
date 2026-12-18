package com.halcyon.agent.model

import com.halcyon.core.AgentModel
import com.halcyon.core.AgentModelReply
import com.halcyon.core.GeminiModelPolicy
import com.halcyon.core.ModelMessage
import com.halcyon.core.ModelToolCall
import com.halcyon.core.ToolDefinition
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import java.util.concurrent.TimeUnit

/**
 * Direct Google Gemini Developer API adapter.
 *
 * Uses the Google AI Studio API key through x-goog-api-key, not an OpenAI
 * Authorization header or an API key in the URL. Gemini's function-call
 * thoughtSignature is preserved exactly through the bounded tool loop.
 */
class GeminiApiClient(
    private val settings: ModelSettings,
) : AgentModel {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(75, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .callTimeout(78, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    override suspend fun complete(
        messages: List<ModelMessage>,
        tools: List<ToolDefinition>,
        screenJpeg: ByteArray?,
    ): AgentModelReply {
        val apiKey = settings.readApiKey()?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Add a Google AI Studio API key in Settings before chatting.")
        val model = settings.model().trim()
        require(GeminiModelPolicy.isValidModelId(model)) {
            "The Gemini model ID is invalid. Use an ID such as gemini-4-hydrogen."
        }

        val endpoint = API_BASE + "/models/" + model + ":generateContent"
        val body = JSONObject()
            .put("contents", messages.toGeminiContents(screenJpeg))
            .put("tools", tools.toGeminiTools())
            .put(
                "generationConfig",
                JSONObject()
                    .put("temperature", 0.2)
                    .put("maxOutputTokens", 4096),
            )

        val systemText = messages
            .filter { it.role == "system" }
            .map { it.content.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        if (systemText.isNotBlank()) {
            body.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText))),
            )
        }

        val request = Request.Builder()
            .url(endpoint)
            .header("x-goog-api-key", apiKey)
            .header("Content-Type", "application/json")
            .post(body.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return suspendCancellableCoroutine { continuation ->
            val call = client.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : okhttp3.Callback {
                override fun onFailure(call: okhttp3.Call, error: java.io.IOException) {
                    if (continuation.isActive) continuation.resumeWithException(error)
                }

                override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                    try {
                        val parsed = response.use { current ->
                            val payload = current.body?.string().orEmpty()
                            val root = runCatching { JSONObject(payload) }.getOrNull()
                                ?: throw IllegalStateException("Gemini returned an unreadable response (" + current.code + ").")
                            if (!current.isSuccessful) {
                                val detail = root.optJSONObject("error")?.optString("message")
                                throw IllegalStateException(
                                    detail?.takeIf { it.isNotBlank() }
                                        ?: "Gemini API request failed (" + current.code + "). Check your AI Studio key, model ID and quota."
                                )
                            }

                            val candidate = root.optJSONArray("candidates")?.optJSONObject(0)
                            val content = candidate?.optJSONObject("content")
                            if (content == null) {
                                val blockReason = root.optJSONObject("promptFeedback")?.optString("blockReason")
                                throw IllegalStateException(
                                    if (!blockReason.isNullOrBlank() && blockReason != "BLOCK_REASON_UNSPECIFIED")
                                        "Gemini did not return a candidate. Prompt block reason: " + blockReason
                                    else "Gemini returned no candidate. Check the prompt and model availability."
                                )
                            }

                            val textParts = mutableListOf<String>()
                            val calls = mutableListOf<ModelToolCall>()
                            val parts = content.optJSONArray("parts") ?: JSONArray()
                            for (index in 0 until parts.length()) {
                                val part = parts.optJSONObject(index) ?: continue
                                val text = part.optString("text")
                                if (text.isNotBlank()) textParts += text

                                val functionCall = part.optJSONObject("functionCall") ?: continue
                                val name = functionCall.optString("name")
                                if (name.isBlank()) continue
                                val args = functionCall.optJSONObject("args") ?: JSONObject()
                                val callId = functionCall.optString("id").takeIf { it.isNotBlank() }
                                val thoughtSignature = part.optString("thoughtSignature").takeIf { it.isNotBlank() }
                                calls += ModelToolCall(
                                    id = callId,
                                    name = name,
                                    arguments = args.toString(),
                                    thoughtSignature = thoughtSignature,
                                )
                            }
                            AgentModelReply(
                                content = textParts.joinToString("\n").takeIf { it.isNotBlank() },
                                toolCalls = calls,
                                providerPartsJson = parts.toString(),
                            )
                        }
                        if (continuation.isActive) continuation.resume(parsed)
                    } catch (error: Throwable) {
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
                }
            })
        }
    }

    private fun List<ModelMessage>.toGeminiContents(screenJpeg: ByteArray?): JSONArray {
        val output = JSONArray()
        val lastUserIndex = indexOfLast { it.role == "user" }
        var pendingFunctionParts = JSONArray()

        fun flushFunctionResponses() {
            if (pendingFunctionParts.length() == 0) return
            output.put(JSONObject().put("role", "function").put("parts", pendingFunctionParts))
            pendingFunctionParts = JSONArray()
        }

        forEachIndexed { index, message ->
            when (message.role) {
                "system" -> Unit

                "tool" -> {
                    val functionResponse = JSONObject()
                        .put("name", message.name ?: "unknown_tool")
                        .put("response", JSONObject().put("result", message.content))
                    message.toolCallId?.let { functionResponse.put("id", it) }
                    pendingFunctionParts.put(JSONObject().put("functionResponse", functionResponse))
                }

                else -> {
                    flushFunctionResponses()
                    val rawParts = if (message.role == "assistant" && message.providerPartsJson != null) {
                        runCatching { JSONArray(message.providerPartsJson) }.getOrNull()
                    } else null
                    val hasRawParts = rawParts != null && rawParts.length() > 0
                    val parts = rawParts ?: JSONArray()
                    if (!hasRawParts) {
                        if (message.content.isNotBlank()) {
                            parts.put(JSONObject().put("text", message.content))
                        }
                        if (message.role == "assistant") {
                            message.toolCalls.forEach { call ->
                                val functionCall = JSONObject()
                                    .put("name", call.name)
                                    .put("args", runCatching { JSONObject(call.arguments) }.getOrDefault(JSONObject()))
                                call.id?.let { functionCall.put("id", it) }
                                val functionPart = JSONObject().put("functionCall", functionCall)
                                call.thoughtSignature?.let { functionPart.put("thoughtSignature", it) }
                                parts.put(functionPart)
                            }
                        }
                    }

                    if (message.role == "user" && index == lastUserIndex && screenJpeg != null) {
                        parts.put(
                            JSONObject().put(
                                "inlineData",
                                JSONObject()
                                    .put("mimeType", "image/jpeg")
                                    .put("data", Base64.getEncoder().encodeToString(screenJpeg)),
                            ),
                        )
                    }

                    if (parts.length() > 0) {
                        val role = if (message.role == "assistant") "model" else "user"
                        output.put(JSONObject().put("role", role).put("parts", parts))
                    }
                }
            }
        }
        flushFunctionResponses()
        return output
    }

    private fun List<ToolDefinition>.toGeminiTools(): JSONArray {
        val declarations = JSONArray()
        forEach { tool ->
            val parameters = JSONObject(tool.parametersJson).apply {
                // Keep the declaration within Gemini's common Schema subset.
                remove("additionalProperties")
            }
            declarations.put(
                JSONObject()
                    .put("name", tool.name)
                    .put("description", tool.description)
                    .put("parameters", parameters),
            )
        }
        return JSONArray().put(JSONObject().put("functionDeclarations", declarations))
    }

    private companion object {
        const val API_BASE = "https://generativelanguage.googleapis.com/v1beta"
    }
}
