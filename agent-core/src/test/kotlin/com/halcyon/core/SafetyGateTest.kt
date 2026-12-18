package com.halcyon.core

import org.junit.Assert.*
import org.junit.Test
import java.time.Instant

class SafetyGateTest {
    private val gate = SafetyGate()

    @Test fun providerEndpointMustBeSecureAndUnambiguous() {
        assertTrue(ProviderEndpointPolicy.isValidBaseUrl("https://api.openai.com/v1"))
        assertFalse(ProviderEndpointPolicy.isValidBaseUrl("http://api.openai.com/v1"))
        assertFalse(ProviderEndpointPolicy.isValidBaseUrl("https://user:secret@example.com/v1"))
        assertFalse(ProviderEndpointPolicy.isValidBaseUrl("https://example.com/v1?token=abc"))
        assertFalse(ProviderEndpointPolicy.isValidBaseUrl("https://example.com/v1#fragment"))
        assertFalse(ProviderEndpointPolicy.isValidBaseUrl("not a URL"))
    }

    @Test fun allowsHttpsButRequiresApproval() {
        val result = gate.evaluate(AgentAction.OpenUrl("https://example.com/path"))
        assertTrue(result.allowed)
        assertTrue(result.requiresApproval)
    }

    @Test fun blocksJavascriptAndFileUrls() {
        assertFalse(gate.evaluate(AgentAction.OpenUrl("javascript:alert(1)")).allowed)
        assertFalse(gate.evaluate(AgentAction.OpenUrl("file:///etc/passwd")).allowed)
    }

    @Test fun messagesAreDraftOnlyAndRequireApproval() {
        val result = gate.evaluate(AgentAction.ComposeSms("+639171234567", "Hello"))
        assertTrue(result.allowed)
        assertTrue(result.requiresApproval)
        assertEquals(ActionRisk.HIGH, result.risk)
    }

    @Test fun blocksPhoneNumbersWithoutEnoughDigits() {
        assertFalse(gate.evaluate(AgentAction.ComposeSms("---", "Hello")).allowed)
        assertFalse(gate.evaluate(AgentAction.ComposeSms("+()..", "Hello")).allowed)
        assertFalse(gate.evaluate(AgentAction.ComposeSms("+1+23", "Hello")).allowed)
    }

    @Test fun rejectsInvalidCalendarRange() {
        val start = Instant.parse("2026-12-18T10:00:00Z")
        val result = gate.evaluate(AgentAction.CreateCalendarEvent("Planning", "", start, start))
        assertFalse(result.allowed)
    }

    @Test fun rejectsOversizedCalendarDescription() {
        val start = Instant.parse("2026-12-18T10:00:00Z")
        val end = Instant.parse("2026-12-18T11:00:00Z")
        val result = gate.evaluate(AgentAction.CreateCalendarEvent("Planning", "x".repeat(2_001), start, end))
        assertFalse(result.allowed)
    }

    @Test fun blocksBlankAppName() {
        assertFalse(gate.evaluate(AgentAction.LaunchApp(" ")).allowed)
    }

    @Test fun emailDraftRequiresValidAddressAndApproval() {
        val allowed = gate.evaluate(AgentAction.ComposeEmail("hello@example.com", "Hello", "Body"))
        assertTrue(allowed.allowed)
        assertTrue(allowed.requiresApproval)
        assertFalse(gate.evaluate(AgentAction.ComposeEmail("not-an-address", "", "Body")).allowed)
    }
}
