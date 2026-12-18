package com.halcyon.core

/** A model message. Tool calls are carried on assistant messages; tool results use toolCallId. */
data class ModelMessage(
    val role: String,
    val content: String,
    val name: String? = null,
    val toolCallId: String? = null,
    val toolCalls: List<ModelToolCall> = emptyList(),
    /** Exact provider-native model parts, retained for protocols such as Gemini thought signatures. */
    val providerPartsJson: String? = null,
)

data class ModelToolCall(
    val id: String?,
    val name: String,
    val arguments: String,
    val thoughtSignature: String? = null,
)

data class ToolDefinition(
    val name: String,
    val description: String,
    /** JSON Schema object, kept as a string so the core remains platform/Jackson independent. */
    val parametersJson: String,
)

data class AgentModelReply(
    val content: String?,
    val toolCalls: List<ModelToolCall> = emptyList(),
    /** Exact provider-native content parts from this response. */
    val providerPartsJson: String? = null,
)

data class ToolExecutionResult(
    val success: Boolean,
    val message: String,
)

data class AgentTurnResult(
    val answer: String,
    val actionsExecuted: Int,
    val wasStoppedByPolicy: Boolean = false,
    /** Exact final model parts, retained with the visible assistant message. */
    val providerPartsJson: String? = null,
)

interface AgentModel {
    suspend fun complete(
        messages: List<ModelMessage>,
        tools: List<ToolDefinition>,
        screenJpeg: ByteArray? = null,
    ): AgentModelReply
}

interface ActionParser {
    fun parse(call: ModelToolCall): AgentAction
}

interface ActionApprovalAuthority {
    suspend fun requestApproval(action: AgentAction): Boolean
}

interface AgentToolExecutor {
    suspend fun execute(action: AgentAction): ToolExecutionResult
}
