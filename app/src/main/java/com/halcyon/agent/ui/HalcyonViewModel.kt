package com.halcyon.agent.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.halcyon.agent.agent.AndroidActionExecutor
import com.halcyon.agent.agent.HalcyonActionParser
import com.halcyon.agent.capture.ScreenContextStore
import com.halcyon.agent.model.ModelSettings
import com.halcyon.agent.model.OpenAiCompatibleClient
import com.halcyon.core.ActionApprovalAuthority
import com.halcyon.core.AgentAction
import com.halcyon.core.AgentLoop
import com.halcyon.core.ModelMessage
import com.halcyon.core.ProviderEndpointPolicy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import java.time.Instant


data class ChatLine(val id: Long, val role: String, val text: String)
data class ApprovalUi(val action: AgentAction, val explanation: String, val riskLabel: String, internal val answer: CompletableDeferred<Boolean>)
data class HalcyonUiState(
    val lines: List<ChatLine> = listOf(ChatLine(1, "assistant", "I'm Halcyon. Tell me what you want to do, or share your screen so I can understand what you're looking at.")),
    val isThinking: Boolean = false,
    val notice: String? = null,
    val pendingApproval: ApprovalUi? = null,
    val screenSharing: Boolean = false,
    val screenFrameAvailable: Boolean = false,
    val endpoint: String = "https://api.openai.com/v1",
    val model: String = "gpt-4.1-mini",
    val hasApiKey: Boolean = false,
    val activity: List<String> = emptyList(),
)

class HalcyonViewModel(application: Application) : AndroidViewModel(application), ActionApprovalAuthority {
    private val settings = ModelSettings(application)
    private val modelClient = OpenAiCompatibleClient(settings)
    private val _state = MutableStateFlow(
        HalcyonUiState(
            endpoint = settings.baseUrl(),
            model = settings.model(),
            hasApiKey = !settings.readApiKey().isNullOrBlank(),
        ),
    )
    val state: StateFlow<HalcyonUiState> = _state.asStateFlow()
    private var pending: ApprovalUi? = null
    private var activeTurn: Job? = null
    private var nextId = 2L

    init {
        viewModelScope.launch {
            ScreenContextStore.latestJpeg.collect { frame ->
                _state.value = _state.value.copy(screenFrameAvailable = frame != null)
            }
        }
        viewModelScope.launch {
            ScreenContextStore.isSharing.collect { sharing ->
                _state.value = _state.value.copy(screenSharing = sharing)
            }
        }
    }

    fun sendMessage(raw: String) {
        val prompt = raw.trim()
        if (prompt.isBlank() || _state.value.isThinking) return
        if (prompt.length > 8_000) {
            setNotice("Requests are limited to 8,000 characters. Split a longer request into smaller steps.")
            return
        }
        val lines = (_state.value.lines + ChatLine(nextId++, "user", prompt)).takeLast(80)
        _state.value = _state.value.copy(lines = lines, isThinking = true, notice = null)
        activeTurn = viewModelScope.launch {
            try {
                val history = lines.takeLast(18).map { ModelMessage(it.role, it.text) }
                val engine = AgentLoop(
                    model = modelClient,
                    parser = HalcyonActionParser(),
                    gate = com.halcyon.core.SafetyGate(),
                    approval = this@HalcyonViewModel,
                    executor = AndroidActionExecutor(getApplication()),
                )
                val frame = ScreenContextStore.latestJpeg.value
                val result = engine.runTurn(history, frame)
                append("assistant", result.answer)
                appendActivity(if (result.actionsExecuted > 0) "${result.actionsExecuted} approved action(s) completed" else "Conversation completed")
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                append("assistant", error.message ?: "Something went wrong. Check your model settings and try again.")
                appendActivity("Request failed")
            } finally {
                _state.value = _state.value.copy(isThinking = false, pendingApproval = null)
                activeTurn = null
            }
        }
    }

    fun stopCurrentTurn() {
        val job = activeTurn ?: return
        if (!job.isActive) return
        pending?.answer?.complete(false)
        job.cancel()
        _state.value = _state.value.copy(notice = "Halcyon is stopping this task…")
        appendActivity("Stop requested by user")
    }

    override suspend fun requestApproval(action: AgentAction): Boolean {
        val deferred = CompletableDeferred<Boolean>()
        val explanation = when (action) {
            is AgentAction.LaunchApp -> "Open ${action.appName} on this phone?"
            is AgentAction.OpenUrl -> "Open this link?\n${action.url}"
            is AgentAction.ComposeSms -> "Prepare an SMS draft to ${action.phoneNumber}?\n\n${action.message}\n\nHalcyon will not send it."
            is AgentAction.ComposeEmail -> "Prepare an email draft to ${action.to}?\nSubject: ${action.subject}\n\n${action.body}\n\nHalcyon will not send it."
            is AgentAction.CreateCalendarEvent -> {
                val formatter = java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM)
                    .withZone(java.time.ZoneId.systemDefault())
                "Prepare a calendar event?\n${action.title}\n${formatter.format(action.startsAt)} → ${formatter.format(action.endsAt)}\n\nDescription: ${action.description.ifBlank { "(none)" }}\n\nYou will review and save it in your calendar app."
            }
            is AgentAction.ShareText -> "Open the Android share sheet with this text?\n\n${action.text}"
        }
        val risk = when (action) {
            is AgentAction.ComposeSms, is AgentAction.ComposeEmail -> "HIGH IMPACT · DRAFT ONLY"
            is AgentAction.LaunchApp -> "LOW IMPACT"
            else -> "USER CONFIRMATION REQUIRED"
        }
        val approval = ApprovalUi(action, explanation, risk, deferred)
        pending = approval
        _state.value = _state.value.copy(pendingApproval = approval)
        return try { deferred.await() } finally {
            if (pending === approval) pending = null
            _state.value = _state.value.copy(pendingApproval = null)
        }
    }

    fun decideApproval(approved: Boolean) {
        pending?.answer?.complete(approved)
        appendActivity(if (approved) "User approved an action" else "User declined an action")
    }

    fun setScreenSharing(value: Boolean) {
        ScreenContextStore.setSharing(value)
        if (!value) ScreenContextStore.clear()
        _state.value = _state.value.copy(screenSharing = value)
        appendActivity(if (value) "Screen sharing started with Android consent" else "Screen sharing stopped")
    }

    fun setNotice(value: String) { _state.value = _state.value.copy(notice = value) }

    fun saveSettings(endpoint: String, model: String, apiKey: String) {
        val cleanEndpoint = endpoint.trim().trimEnd('/')
        val cleanModel = model.trim()
        if (!ProviderEndpointPolicy.isValidBaseUrl(cleanEndpoint)) {
            setNotice("Use a valid HTTPS provider base URL without credentials, query strings or fragments.")
            return
        }
        if (cleanModel.isBlank()) {
            setNotice("Enter a model name.")
            return
        }
        if (_state.value.isThinking) stopCurrentTurn()
        runCatching {
            settings.save(cleanEndpoint, cleanModel)
            if (apiKey.isNotBlank()) settings.saveApiKey(apiKey.trim())
            _state.value = _state.value.copy(
                endpoint = cleanEndpoint,
                model = cleanModel,
                hasApiKey = !settings.readApiKey().isNullOrBlank(),
                notice = "Settings saved on this device.",
            )
        }.onFailure { setNotice(it.message ?: "Could not save settings.") }
    }

    fun clearApiKey() {
        if (_state.value.isThinking) stopCurrentTurn()
        settings.clearApiKey()
        _state.value = _state.value.copy(hasApiKey = false, notice = "API key removed from this device.")
    }

    fun clearConversation() {
        if (_state.value.isThinking) stopCurrentTurn()
        _state.value = _state.value.copy(
            lines = listOf(ChatLine(nextId++, "assistant", "Conversation cleared. What would you like to do?")),
            notice = "Conversation cleared from memory.",
        )
    }

    private fun append(role: String, text: String) {
        _state.value = _state.value.copy(lines = (_state.value.lines + ChatLine(nextId++, role, text)).takeLast(80))
    }

    private fun appendActivity(item: String) {
        _state.value = _state.value.copy(activity = (listOf("${Instant.now()} · $item") + _state.value.activity).take(30))
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HalcyonViewModel::class.java)) return HalcyonViewModel(application) as T
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
