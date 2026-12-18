package com.halcyon.core

import java.time.Instant

sealed interface AgentAction {
    data class LaunchApp(val appName: String) : AgentAction
    data class OpenUrl(val url: String) : AgentAction
    data class ComposeSms(val phoneNumber: String, val message: String) : AgentAction
    data class ComposeEmail(val to: String, val subject: String, val body: String) : AgentAction
    data class CreateCalendarEvent(
        val title: String,
        val description: String,
        val startsAt: Instant,
        val endsAt: Instant,
    ) : AgentAction
    data class ShareText(val text: String) : AgentAction
}

enum class ActionRisk { LOW, MEDIUM, HIGH, BLOCKED }

data class GateDecision(
    val allowed: Boolean,
    val requiresApproval: Boolean,
    val risk: ActionRisk,
    val explanation: String,
)

/** Device-side policy. No model response can waive this check or approve an action. */
class SafetyGate {
    fun evaluate(action: AgentAction): GateDecision = when (action) {
        is AgentAction.LaunchApp -> if (action.appName.isBlank() || action.appName.length > 80) {
            blocked("The app name is missing or too long.")
        } else approval(ActionRisk.LOW, "Open ${action.appName} after you approve it.")

        is AgentAction.OpenUrl -> {
            val uri = runCatching { java.net.URI(action.url.trim()) }.getOrNull()
            val valid = uri != null && uri.isAbsolute &&
                uri.scheme?.lowercase() in setOf("https", "http") &&
                !uri.host.isNullOrBlank() && uri.userInfo == null && action.url.length <= 2_048
            if (valid) approval(ActionRisk.MEDIUM, "Open this link in another app or browser.")
            else blocked("Only valid HTTP or HTTPS links can be opened.")
        }

        is AgentAction.ComposeSms -> {
            val normalizedNumber = action.phoneNumber.trim()
            val digitCount = normalizedNumber.count(Char::isDigit)
            val numberOk = normalizedNumber.matches(Regex("^\\+?[0-9(). -]{2,31}$")) && digitCount in 3..20
            if (numberOk && action.message.isNotBlank() && action.message.length <= 3_000)
                approval(ActionRisk.HIGH, "Prepare an SMS draft. Halcyon will not send it.")
            else blocked("The phone number or message is invalid.")
        }

        is AgentAction.ComposeEmail -> {
            val emailOk = action.to.trim().matches(Regex("""^[^\s@]+@[^\s@]+\.[^\s@]+$"""))
            if (emailOk && action.subject.length <= 200 && action.body.length <= 4_000)
                approval(ActionRisk.HIGH, "Prepare an email draft. Halcyon will not send it.")
            else blocked("The email address or message is invalid.")
        }

        is AgentAction.CreateCalendarEvent -> {
            val duration = runCatching { java.time.Duration.between(action.startsAt, action.endsAt) }.getOrNull()
            if (action.title.isNotBlank() && action.title.length <= 200 && action.description.length <= 2_000 &&
                duration != null && !duration.isNegative && !duration.isZero &&
                duration <= java.time.Duration.ofDays(3))
                approval(ActionRisk.MEDIUM, "Open a calendar draft for your review. Halcyon will not silently save it.")
            else blocked("The event title, description or time range is invalid.")
        }

        is AgentAction.ShareText -> if (action.text.isNotBlank() && action.text.length <= 5_000)
            approval(ActionRisk.MEDIUM, "Open Android's share sheet with this text.")
        else blocked("The shared text is empty or too long.")
    }

    private fun approval(risk: ActionRisk, explanation: String) =
        GateDecision(allowed = true, requiresApproval = true, risk = risk, explanation = explanation)

    private fun blocked(reason: String) =
        GateDecision(allowed = false, requiresApproval = false, risk = ActionRisk.BLOCKED, explanation = reason)
}
