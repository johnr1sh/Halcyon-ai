package com.halcyon.agent.agent

import com.halcyon.core.ActionParser
import com.halcyon.core.AgentAction
import com.halcyon.core.ModelToolCall
import org.json.JSONObject
import java.time.Instant

class HalcyonActionParser : ActionParser {
    override fun parse(call: ModelToolCall): AgentAction {
        val args = JSONObject(call.arguments)
        return when (call.name) {
            "launch_app" -> AgentAction.LaunchApp(args.getString("app_name"))
            "open_url" -> AgentAction.OpenUrl(args.getString("url"))
            "compose_sms" -> AgentAction.ComposeSms(args.getString("phone_number"), args.getString("message"))
            "compose_email" -> AgentAction.ComposeEmail(
                args.getString("to"), args.optString("subject"), args.optString("body"),
            )
            "create_calendar_event" -> AgentAction.CreateCalendarEvent(
                args.getString("title"),
                args.optString("description"),
                Instant.parse(args.getString("starts_at")),
                Instant.parse(args.getString("ends_at")),
            )
            "share_text" -> AgentAction.ShareText(args.getString("text"))
            else -> throw IllegalArgumentException("Unknown Halcyon action: ${call.name}")
        }
    }
}
