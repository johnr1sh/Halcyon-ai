package com.halcyon.agent.agent

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.telephony.PhoneNumberUtils
import android.net.Uri
import com.halcyon.core.AgentAction
import com.halcyon.core.AgentToolExecutor
import com.halcyon.core.ToolExecutionResult

class AndroidActionExecutor(private val context: Context) : AgentToolExecutor {
    override suspend fun execute(action: AgentAction): ToolExecutionResult = runCatching {
        when (action) {
            is AgentAction.LaunchApp -> launchApp(action.appName)
            is AgentAction.OpenUrl -> openUrl(action.url)
            is AgentAction.ComposeSms -> composeSms(action.phoneNumber, action.message)
            is AgentAction.ComposeEmail -> composeEmail(action.to, action.subject, action.body)
            is AgentAction.CreateCalendarEvent -> createCalendarEvent(action)
            is AgentAction.ShareText -> shareText(action.text)
        }
    }.getOrElse { ToolExecutionResult(false, it.message ?: "Android could not complete the action.") }

    private fun launchApp(name: String): ToolExecutionResult {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidates = context.packageManager.queryIntentActivities(launcher, 0)
        val exact = candidates.firstOrNull { it.loadLabel(context.packageManager).toString().equals(name, true) }
        val matches = candidates.filter { it.loadLabel(context.packageManager).toString().contains(name, true) }
        val chosen = exact ?: matches.singleOrNull()
            ?: return ToolExecutionResult(false, "I couldn't identify one installed app named '$name'. Please provide its exact app name.")
        val intent = context.packageManager.getLaunchIntentForPackage(chosen.activityInfo.packageName)
            ?: return ToolExecutionResult(false, "Android did not provide a launch intent for $name.")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolExecutionResult(true, "Opened ${chosen.loadLabel(context.packageManager)}.")
    }

    private fun openUrl(value: String): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(value)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(Intent.createChooser(intent, "Open link").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return ToolExecutionResult(true, "Opened the Android link chooser for $value.")
    }

    private fun composeSms(phone: String, message: String): ToolExecutionResult {
        val normalized = PhoneNumberUtils.normalizeNumber(phone)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", normalized, null))
            .putExtra("sms_body", message)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolExecutionResult(true, "Opened an SMS draft. It has not been sent.")
    }

    private fun composeEmail(to: String, subject: String, body: String): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", to, null))
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolExecutionResult(true, "Opened an email draft. It has not been sent.")
    }

    private fun createCalendarEvent(action: AgentAction.CreateCalendarEvent): ToolExecutionResult {
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, action.title)
            .putExtra(CalendarContract.Events.DESCRIPTION, action.description)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, action.startsAt.toEpochMilli())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, action.endsAt.toEpochMilli())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return ToolExecutionResult(true, "Opened a calendar event draft. Review and save it in your calendar app.")
    }

    private fun shareText(text: String): ToolExecutionResult {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, "Share with").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return ToolExecutionResult(true, "Opened Android's share sheet.")
    }
}
