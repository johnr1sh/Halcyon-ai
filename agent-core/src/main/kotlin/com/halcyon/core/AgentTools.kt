package com.halcyon.core

object AgentTools {
    val definitions: List<ToolDefinition> = listOf(
        ToolDefinition(
            name = "launch_app",
            description = "Open an installed Android app by its visible app name. Never claim it opened unless the tool succeeds.",
            parametersJson = """{"type":"object","properties":{"app_name":{"type":"string","description":"Visible app name, e.g. Maps or YouTube"}},"required":["app_name"],"additionalProperties":false}""",
        ),
        ToolDefinition(
            name = "open_url",
            description = "Open a normal HTTP or HTTPS URL in an Android app or browser.",
            parametersJson = """{"type":"object","properties":{"url":{"type":"string"}},"required":["url"],"additionalProperties":false}""",
        ),
        ToolDefinition(
            name = "compose_sms",
            description = "Prepare an SMS draft in the user's messaging app. It must never be sent by the agent.",
            parametersJson = """{"type":"object","properties":{"phone_number":{"type":"string"},"message":{"type":"string"}},"required":["phone_number","message"],"additionalProperties":false}""",
        ),
        ToolDefinition(
            name = "compose_email",
            description = "Prepare an email draft in a mail app. It must never be sent by the agent.",
            parametersJson = """{"type":"object","properties":{"to":{"type":"string"},"subject":{"type":"string"},"body":{"type":"string"}},"required":["to","subject","body"],"additionalProperties":false}""",
        ),
        ToolDefinition(
            name = "create_calendar_event",
            description = "Open a calendar event draft for the user to review and save. Use ISO-8601 timestamps with timezone offsets.",
            parametersJson = """{"type":"object","properties":{"title":{"type":"string"},"description":{"type":"string"},"starts_at":{"type":"string"},"ends_at":{"type":"string"}},"required":["title","description","starts_at","ends_at"],"additionalProperties":false}""",
        ),
        ToolDefinition(
            name = "share_text",
            description = "Open Android's share sheet with text the user asked to share.",
            parametersJson = """{"type":"object","properties":{"text":{"type":"string"}},"required":["text"],"additionalProperties":false}""",
        ),
    )
}
