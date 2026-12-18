# Google AI Studio and Gemini API

Halcyon uses the **Gemini Developer API** with an API key created in Google AI Studio. It does not call OpenAI.

## Set up a key

1. Open [Google AI Studio API keys](https://aistudio.google.com/apikey).
2. Select or create a Google Cloud project and create a Gemini API key.
3. Paste that key into Halcyon → Settings → Google AI Studio.
4. Keep the default model ID `gemini-4-hydrogen`, or enter another model available to the selected project.

Google's API-key documentation notes that new keys created in AI Studio use its authorization-key flow by default. Halcyon sends the key using the `x-goog-api-key` HTTP header. Do not paste the key into prompts, screenshots, issue reports or source control.

## Wire protocol

Halcyon uses the Gemini Developer API REST endpoint:

```text
POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent
x-goog-api-key: <your AI Studio key>
Content-Type: application/json
```

- Agent system instructions are sent as `systemInstruction`.
- Conversation history is mapped to Gemini `user`, `model` and `function` contents.
- Native tools are sent as `tools[].functionDeclarations[]`.
- Model tool calls are read from `parts[].functionCall`.
- Approved device action results are returned together in one `user` content turn containing `functionResponse` parts, in the same order as the model's calls.
- Opt-in screen context is sent as JPEG `inlineData` only with a user-submitted prompt.
- HTTP redirects and automatic retries are disabled for API-key-bearing requests.

## Gemini thought signatures

Gemini 3 and Gemini 4 models can attach an opaque `thoughtSignature` to function-call parts. Google's REST documentation requires the signature to be sent back unchanged for function calling. Halcyon stores it on the corresponding `ModelToolCall` and reattaches it to that exact function-call part during the next model request. Do not normalize, decode, summarize or fabricate this value.

## Default model

The default is `gemini-4-hydrogen`. Google's current model-selection guide describes Hydrogen as a fast, cost-efficient model for everyday and agentic workflows, and lists it as available on the free and paid API tiers. Other model availability, rate limits and prices depend on Google's live catalog and the user's project.

## Data and billing

Prompts and any user-submitted screen frame leave the phone and are processed by Google's Gemini API under the Google account/project associated with the key. Review the current [Gemini API terms](https://ai.google.dev/gemini-api/terms), [pricing](https://ai.google.dev/gemini-api/docs/pricing), [rate limits](https://ai.google.dev/gemini-api/docs/rate-limits) and [API key guidance](https://ai.google.dev/gemini-api/docs/api-key). Halcyon does not proxy requests through a Halcyon backend and does not include a shared API key.
