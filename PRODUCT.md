# Halcyon product brief

## Product thesis

Halcyon is an AI companion that understands a user's Android phone and helps complete tasks through native, inspectable, user-approved actions.

## Product principles

1. **Phone-native:** Android is the product environment, not a small desktop viewport.
2. **User-owned context:** screen and microphone access are explicit, contextual and revocable.
3. **Observe before acting:** use available context and verify native action outcomes; never invent success.
4. **Approval is a hard boundary:** the app, not the model, decides whether an action is allowed and whether confirmation is required.
5. **Small capabilities, composable tools:** start with native intents and expand only when Android offers a supported capability.
6. **Interruptible by design:** bounded turns, cancellation and clear active-session state.
7. **Honest capability disclosure:** distinguish screen interpretation, guided steps and actions that Android can actually perform.

## Primary experience

- Open Halcyon from the launcher or its user-pinned Quick Settings tile.
- Speak or type a goal.
- Optionally share one app or the display using Android's system prompt.
- Halcyon reasons about the user request and visible context.
- It proposes one native action at a time.
- The user approves or declines.
- Halcyon executes the intent and reports the real result.

## Initial supported actions

- Launch an installed app by visible app name.
- Open HTTP(S) URLs.
- Prepare SMS and email drafts without sending.
- Prepare calendar event drafts without silently saving.
- Open the Android share sheet with text.

## Explicit non-goals for v0.1

- General-purpose autonomous accessibility automation.
- Stealth screen capture or microphone recording.
- Auto-sending communications or posting content.
- Payments, purchases, account recovery or credential entry.
- Hidden persistence of screenshots, transcripts or chat history.
- Unbounded background agents.
