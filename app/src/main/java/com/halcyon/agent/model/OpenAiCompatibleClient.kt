package com.halcyon.agent.model

import android.util.Base64
import com.halcyon.core.AgentModel
import com.halcyon.core.AgentModelReply
import com.halcyon.core.ModelMessage
import com.halcyon.core.ModelToolCall
import com.halcyon.core.ProviderEndpointPolicy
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
import java.util.concurrent.TimeUnit

class OpenAiCompatibleClient(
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
            ?: throw IllegalStateException("Add a model API key in Settings before chatting.")
        val baseUrl = settings.baseUrl().trimEnd('/')
        require(ProviderEndpointPolicy.isValidBaseUrl(baseUrl)) {
            "The provider endpoint must be a valid HTTPS base URL."
        }
        val endpoint = "$baseUrl/chat/completions"
        val json = JSONObject()
            .put("model", settings.model())
            .put("messages", messages.toJsonArray(screenJpeg))
            .put("temperature", 0.2)
            .put("tool_choice", "auto")
            .put("tools", tools.toJsonArray())

        val request = Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $apiKey")
            .header("Content-Type", "application/json")
            .post(json.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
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
                            if (!current.isSuccessful) {
                                val detail = runCatching {
                                    JSONObject(payload).optJSONObject("error")?.optString("message")
                                }.getOrNull()
                                throw IllegalStateException(
                                    detail?.takeIf { it.isNotBlank() }
                                        ?: "Model request failed (${current.code}). Check provider settings."
                                )
                            }
                            val root = JSONObject(payload)
                            val message = root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")
                                ?: throw IllegalStateException("The model returned an empty response.")
                            val content = (message.opt("content") as? String).orEmpty()
                            val calls = mutableListOf<ModelToolCall>()
                            val toolArray = message.optJSONArray("tool_calls") ?: JSONArray()
                            for (index in 0 until toolArray.length()) {
                                val item = toolArray.optJSONObject(index) ?: continue
                                val function = item.optJSONObject("function") ?: continue
                                calls += ModelToolCall(
                                    id = item.optString("id", "tool-$index"),
                                    name = function.optString("name"),
                                    arguments = function.optString("arguments", "{}"),
                                )
                            }
                            AgentModelReply(content = content, toolCalls = calls)
                        }
                        if (continuation.isActive) continuation.resume(parsed)
                    } catch (error: Throwable) {
                        if (continuation.isActive) continuation.resumeWithException(error)
                    }
                }
            })
        }
    }

    private fun List<ModelMessage>.toJsonArray(screenJpeg: ByteArray?): JSONArray {
        val output = JSONArray()
        var imageAttached = false
        for (message in this) {
            val item = JSONObject().put("role", message.role)
            if (message.role == "tool") {
                item.put("tool_call_id", message.toolCallId ?: "")
                item.put("name", message.name ?: "tool")
                item.put("content", message.content)
            } else {
                val isLastUser = message.role == "user" && !imageAttached && screenJpeg != null && this.lastOrNull { it.role == "user" } === message
                if (isLastUser) {
                    val content = JSONArray()
                        .put(JSONObject().put("type", "text").put("text", message.content))
                        .put(JSONObject().put("type", "image_url").put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,${Base64.encodeToString(screenJpeg, Base64.NO_WRAP)}"),
                        ))
                    item.put("content", content)
                    imageAttached = true
                } else {
                    item.put("content", message.content)
                }
                if (message.toolCalls.isNotEmpty()) {
                    val array = JSONArray()
                    message.toolCalls.forEach { call ->
                        array.put(JSONObject()
                            .put("id", call.id)
                            .put("type", "function")
                            .put("function", JSONObject().put("name", call.name).put("arguments", call.arguments)))
                    }
                    item.put("tool_calls", array)
                }
            }
            output.put(item)
        }
        return output
    }

    private fun List<ToolDefinition>.toJsonArray(): JSONArray = JSONArray().also { array ->
        forEach { tool ->
            array.put(JSONObject()
                .put("type", "function")
                .put("function", JSONObject()
                    .put("name", tool.name)
                    .put("description", tool.description)
                    .put("parameters", JSONObject(tool.parametersJson))))
        }
    }
}
