package com.halcyon.core

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AgentLoopTest {
    @Test fun declinedActionStopsTheTurnBeforeAnotherModelRound() = runBlocking {
        var modelCalls = 0
        var executorCalls = 0
        val model = object : AgentModel {
            override suspend fun complete(messages: List<ModelMessage>, tools: List<ToolDefinition>, screenJpeg: ByteArray?): AgentModelReply {
                modelCalls++
                return AgentModelReply(null, listOf(ModelToolCall("call-1", "launch_app", "{\"app_name\":\"Maps\"}")))
            }
        }
        val parser = object : ActionParser {
            override fun parse(call: ModelToolCall) = AgentAction.LaunchApp("Maps")
        }
        val approval = object : ActionApprovalAuthority {
            override suspend fun requestApproval(action: AgentAction) = false
        }
        val executor = object : AgentToolExecutor {
            override suspend fun execute(action: AgentAction): ToolExecutionResult {
                executorCalls++
                return ToolExecutionResult(true, "opened")
            }
        }

        val result = AgentLoop(model, parser, SafetyGate(), approval, executor)
            .runTurn(listOf(ModelMessage("user", "Open Maps")))

        assertEquals(1, modelCalls)
        assertEquals(0, executorCalls)
        assertTrue(result.wasStoppedByPolicy)
        assertTrue(result.answer.contains("stopped", ignoreCase = true))
    }

    @Test fun approvedActionExecutesAndReportsActualResult() = runBlocking {
        var calls = 0
        val model = object : AgentModel {
            override suspend fun complete(messages: List<ModelMessage>, tools: List<ToolDefinition>, screenJpeg: ByteArray?): AgentModelReply {
                calls++
                return if (calls == 1) AgentModelReply(null, listOf(ModelToolCall("call-1", "launch_app", "{}")))
                else AgentModelReply("Maps is open.")
            }
        }
        var executed = false
        val parser = object : ActionParser { override fun parse(call: ModelToolCall) = AgentAction.LaunchApp("Maps") }
        val approval = object : ActionApprovalAuthority { override suspend fun requestApproval(action: AgentAction) = true }
        val executor = object : AgentToolExecutor {
            override suspend fun execute(action: AgentAction): ToolExecutionResult {
                executed = true
                return ToolExecutionResult(true, "Opened Maps.")
            }
        }

        val result = AgentLoop(model, parser, SafetyGate(), approval, executor)
            .runTurn(listOf(ModelMessage("user", "Open Maps")))

        assertTrue(executed)
        assertEquals(1, result.actionsExecuted)
        assertEquals("Maps is open.", result.answer)
    }

    @Test fun cancellationDuringApprovalPropagatesWithoutExecuting() = runBlocking {
        var executions = 0
        val model = object : AgentModel {
            override suspend fun complete(messages: List<ModelMessage>, tools: List<ToolDefinition>, screenJpeg: ByteArray?) =
                AgentModelReply(null, listOf(ModelToolCall("call-1", "launch_app", "{}")))
        }
        val parser = object : ActionParser { override fun parse(call: ModelToolCall) = AgentAction.LaunchApp("Maps") }
        val approval = object : ActionApprovalAuthority {
            override suspend fun requestApproval(action: AgentAction): Boolean = throw kotlinx.coroutines.CancellationException("Stopped")
        }
        val executor = object : AgentToolExecutor {
            override suspend fun execute(action: AgentAction): ToolExecutionResult {
                executions++
                return ToolExecutionResult(true, "opened")
            }
        }
        try {
            AgentLoop(model, parser, SafetyGate(), approval, executor).runTurn(listOf(ModelMessage("user", "Open Maps")))
            fail("Cancellation should propagate")
        } catch (_: kotlinx.coroutines.CancellationException) {
            assertEquals(0, executions)
        }
    }
    @Test fun providerNativePartsAndThoughtSignaturesSurviveToolRoundTrip() = runBlocking {
        val originalToolParts = """[{"functionCall":{"name":"launch_app","args":{"app_name":"Maps"}},"thoughtSignature":"opaque-signature-123"}]"""
        val finalTextParts = """[{"text":"Maps is open.","thoughtSignature":"final-signature-456"}]"""
        var modelCalls = 0
        var observedToolParts: String? = null
        val model = object : AgentModel {
            override suspend fun complete(messages: List<ModelMessage>, tools: List<ToolDefinition>, screenJpeg: ByteArray?): AgentModelReply {
                modelCalls++
                if (modelCalls == 1) {
                    return AgentModelReply(
                        content = null,
                        toolCalls = listOf(ModelToolCall("call-1", "launch_app", """{"app_name":"Maps"}""")),
                        providerPartsJson = originalToolParts,
                    )
                }
                observedToolParts = messages.last { it.role == "assistant" }.providerPartsJson
                return AgentModelReply(
                    content = "Maps is open.",
                    providerPartsJson = finalTextParts,
                )
            }
        }
        val parser = object : ActionParser {
            override fun parse(call: ModelToolCall) = AgentAction.LaunchApp("Maps")
        }
        val approval = object : ActionApprovalAuthority {
            override suspend fun requestApproval(action: AgentAction) = true
        }
        val executor = object : AgentToolExecutor {
            override suspend fun execute(action: AgentAction) = ToolExecutionResult(true, "Opened Maps.")
        }

        val result = AgentLoop(model, parser, SafetyGate(), approval, executor)
            .runTurn(listOf(ModelMessage("user", "Open Maps")))

        assertEquals(2, modelCalls)
        assertEquals(originalToolParts, observedToolParts)
        assertEquals(finalTextParts, result.providerPartsJson)
    }

}
