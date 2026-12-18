package com.halcyon.agent.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

private val Ink = Color(0xFF080B12)
private val Panel = Color(0xFF111A28)
private val PanelRaised = Color(0xFF162236)
private val Cyan = Color(0xFF76E4FF)
private val Mint = Color(0xFF8DF5D0)
private val Muted = Color(0xFF91A2B8)

@Composable
fun HalcyonApp(
    viewModel: HalcyonViewModel,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf("home") }
    Surface(color = Ink, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111D31), Ink, Color(0xFF080B12))))) {
            Column(Modifier.fillMaxSize()) {
                TopBar(state.hasApiKey, onSettings = { tab = "settings" })
                when (tab) {
                    "home" -> HomeScreen(state, viewModel, onRequestScreenShare, onStopScreenShare)
                    "activity" -> ActivityScreen(state.activity)
                    else -> SettingsScreen(state, viewModel)
                }
                NavigationBar(
                    modifier = Modifier.navigationBarsPadding(),
                    containerColor = Color(0xFF0C121D),
                    tonalElevation = 0.dp,
                ) {
                    NavigationBarItem(selected = tab == "home", onClick = { tab = "home" }, icon = { Icon(Icons.Rounded.AutoAwesome, null) }, label = { Text("Halcyon") })
                    NavigationBarItem(selected = tab == "activity", onClick = { tab = "activity" }, icon = { Icon(Icons.Rounded.Timeline, null) }, label = { Text("Activity") })
                    NavigationBarItem(selected = tab == "settings", onClick = { tab = "settings" }, icon = { Icon(Icons.Rounded.Tune, null) }, label = { Text("Settings") })
                }
            }
            state.pendingApproval?.let { approval ->
                AlertDialog(
                    onDismissRequest = { viewModel.decideApproval(false) },
                    containerColor = PanelRaised,
                    title = { Text("Halcyon wants to act", color = Color.White, fontWeight = FontWeight.SemiBold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(approval.riskLabel, color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(approval.explanation, color = Color(0xFFD8E2F0))
                            Text("Nothing happens until you approve. You can decline at any time.", color = Muted, fontSize = 12.sp)
                        }
                    },
                    confirmButton = { TextButton(onClick = { viewModel.decideApproval(true) }) { Text("Approve", color = Mint) } },
                    dismissButton = { TextButton(onClick = { viewModel.decideApproval(false) }) { Text("Decline", color = Color(0xFFFFA6A6)) } },
                )
            }
        }
    }
}

@Composable
private fun TopBar(hasKey: Boolean, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 22.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(13.dp)).background(Brush.linearGradient(listOf(Color(0xFF244D65), Color(0xFF13243A)))), contentAlignment = Alignment.Center) {
                Text("H", color = Cyan, fontWeight = FontWeight.Black, fontSize = 23.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Text("HALCYON", color = Color.White, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp, fontSize = 15.sp)
                Text("ANDROID INTELLIGENCE", color = Muted, fontSize = 8.sp, letterSpacing = 1.5.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.clip(CircleShape).background(if (hasKey) Color(0xFF12352F) else Color(0xFF382B1B)).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(if (hasKey) Mint else Color(0xFFFFC47A)))
                Text(if (hasKey) "KEY SAVED" else "SETUP", color = if (hasKey) Mint else Color(0xFFFFC47A), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            }
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Muted) }
        }
    }
}

@Composable
private fun HomeScreen(
    state: HalcyonUiState,
    viewModel: HalcyonViewModel,
    onRequestScreenShare: () -> Unit,
    onStopScreenShare: () -> Unit,
) {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: android.os.Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() { isListening = true }
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false; viewModel.setNotice("Speech recognition stopped. Please try again.") }
            override fun onResults(results: android.os.Bundle?) {
                isListening = false
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) viewModel.sendMessage(spoken)
            }
            override fun onPartialResults(partialResults: android.os.Bundle?) = Unit
            override fun onEvent(eventType: Int, params: android.os.Bundle?) = Unit
        })
        onDispose { recognizer?.destroy() }
    }
    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecognition(recognizer, context) else viewModel.setNotice("Microphone permission was not granted.")
    }

    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 20.dp)) {
        Column(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("YOUR PHONE, UNDERSTOOD.", color = Muted, fontSize = 10.sp, letterSpacing = 2.0.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(7.dp))
            Text("What can I take care of?", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text("Speak naturally. Stay in control.", color = Muted, fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            HalcyonOrb(isListening || state.isThinking)
        }

        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ContextChip(
                icon = if (state.screenSharing) Icons.Rounded.Visibility else Icons.Rounded.ScreenShare,
                title = if (state.screenSharing) "Screen sharing" else "Share screen",
                detail = when { state.screenSharing && state.screenFrameAvailable -> "Context ready"; state.screenSharing -> "Waiting for first frame"; else -> "Optional" },
                active = state.screenSharing,
                modifier = Modifier.weight(1f),
                onClick = { if (state.screenSharing) onStopScreenShare() else onRequestScreenShare() },
            )
            ContextChip(
                icon = Icons.Rounded.Lock,
                title = "Safety gate",
                detail = "Always on",
                active = true,
                modifier = Modifier.weight(1f),
                onClick = { viewModel.setNotice("Every device action is checked locally and requires your approval.") },
            )
        }

        if (state.screenSharing) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF152B37)).padding(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(Icons.Rounded.Info, null, tint = Cyan, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Screen sharing is active. The latest frame is sent to your configured model only when you submit a prompt. Check for passwords or private content first.",
                    color = Color(0xFFD5E8F0), fontSize = 10.sp, lineHeight = 15.sp,
                )
            }
            Spacer(Modifier.height(7.dp))
        }

        if (!state.hasApiKey) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(Color(0xFF342A1B)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Key, null, tint = Color(0xFFFFC47A))
                Spacer(Modifier.width(9.dp))
                Text("Connect a model provider in Settings to activate Halcyon's agent brain.", color = Color(0xFFFFE1B2), fontSize = 11.sp)
            }
            Spacer(Modifier.height(8.dp))
        }

        Text("CONVERSATION", color = Muted, fontSize = 9.sp, letterSpacing = 1.7.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 7.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 10.dp),
        ) {
            items(state.lines, key = { it.id }) { line -> ChatBubble(line) }
            if (state.isThinking) item { ThinkingBubble() }
        }

        state.notice?.let { notice ->
            Text(notice, color = Color(0xFFFFD69B), fontSize = 11.sp, modifier = Modifier.padding(bottom = 7.dp))
        }
        Surface(
            color = Panel,
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF24364D)),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
            Column(Modifier.padding(10.dp)) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Ask Halcyon anything…", color = Muted, fontSize = 14.sp) },
                    minLines = 1,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = Cyan,
                    ),
                )
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                            startRecognition(recognizer, context)
                        } else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }, enabled = !state.isThinking) {
                        Icon(if (isListening) Icons.Rounded.GraphicEq else Icons.Rounded.Mic, contentDescription = "Speak", tint = if (isListening) Mint else Muted)
                    }
                    Text(if (isListening) "Listening…" else "Voice input", color = Muted, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (state.isThinking) viewModel.stopCurrentTurn()
                            else { viewModel.sendMessage(prompt); prompt = "" }
                        },
                        enabled = state.isThinking || prompt.isNotBlank(),
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state.isThinking) Color(0xFFFFC0C0) else Color(0xFFB7F4FF),
                            contentColor = Color(0xFF0A1724),
                        ),
                        contentPadding = PaddingValues(horizontal = 17.dp, vertical = 9.dp),
                    ) {
                        Text(if (state.isThinking) "Stop" else "Send", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Spacer(Modifier.width(6.dp))
                        Icon(if (state.isThinking) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward, null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

private fun startRecognition(recognizer: SpeechRecognizer?, context: android.content.Context) {
    if (recognizer == null) return
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Halcyon")
    }
    runCatching { recognizer.startListening(intent) }
}

@Composable
private fun HalcyonOrb(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "halcyon-orb")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = if (active) 1.13f else 1.04f,
        animationSpec = infiniteRepeatable(tween(if (active) 680 else 2_100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb-pulse",
    )
    Canvas(Modifier.size(142.dp)) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension * 0.27f
        drawCircle(Brush.radialGradient(listOf(Color(0x4437C5E8), Color(0x0037C5E8)), center, radius * 2.9f), radius * 2.9f)
        drawCircle(Color(0x3376E4FF), radius * 1.55f * pulse, style = Stroke(width = 1.4.dp.toPx()))
        drawCircle(Color(0x558DF5D0), radius * 1.28f, style = Stroke(width = 1.dp.toPx()))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFB7F4FF), Color(0xFF54BBD8), Color(0xFF1A3956)), center, radius * 1.25f), radius * pulse)
        drawCircle(Color.White.copy(alpha = 0.55f), radius * 0.12f, Offset(center.x - radius * 0.28f, center.y - radius * 0.31f))
        drawArc(Color(0xFFDAFAFF).copy(alpha = 0.5f), 205f, 105f, false, topLeft = Offset(center.x - radius * 1.15f, center.y - radius * 1.15f), size = androidx.compose.ui.geometry.Size(radius * 2.3f, radius * 2.3f), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun ContextChip(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, detail: String, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(modifier.clip(RoundedCornerShape(15.dp)).background(if (active) Color(0xFF142C37) else Panel).border(1.dp, if (active) Color(0xFF285A68) else Color(0xFF243247), RoundedCornerShape(15.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) Cyan else Muted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, color = if (active) Mint else Muted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun ChatBubble(line: ChatLine) {
    val user = line.role == "user"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Column(Modifier.widthIn(max = 310.dp).clip(RoundedCornerShape(17.dp)).background(if (user) Color(0xFF183447) else Panel).border(1.dp, if (user) Color(0xFF2C566B) else Color(0xFF1C2B3D), RoundedCornerShape(17.dp)).padding(horizontal = 13.dp, vertical = 11.dp)) {
            if (!user) Text("HALCYON", color = Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text(line.text, color = Color(0xFFE6EDF6), fontSize = 13.sp, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun ThinkingBubble() {
    Row(Modifier.clip(RoundedCornerShape(15.dp)).background(Panel).padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(13.dp), color = Cyan, strokeWidth = 1.5.dp)
        Spacer(Modifier.width(9.dp))
        Text("Thinking through the next step…", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ActivityScreen(activity: List<String>) {
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Activity", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("A local record of this session's actions.", color = Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))
        if (activity.isEmpty()) Text("No actions yet. Approved actions will appear here.", color = Muted, fontSize = 13.sp)
        else LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            items(activity) { item ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(Panel).padding(13.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = Mint, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(item, color = Color(0xFFD7E2EF), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(state: HalcyonUiState, viewModel: HalcyonViewModel) {
    val context = LocalContext.current
    var model by remember(state.model) { mutableStateOf(state.model) }
    var apiKey by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Text("Google AI Studio", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("Connect Halcyon directly to Google's Gemini Developer API. Your API key is encrypted with Android Keystore on this phone.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        SettingsField("Gemini model ID", model, { model = it }, "gemini-4-hydrogen")
        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(if (state.hasApiKey) "Replace Google AI Studio API key (optional)" else "Google AI Studio API key") },
            placeholder = { Text("Paste your Gemini API key") },
            singleLine = true,
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            colors = settingsFieldColors(),
        )
        TextButton(
            onClick = {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://aistudio.google.com/apikey")))
                }.onFailure { viewModel.setNotice("Could not open Google AI Studio in a browser.") }
            },
            modifier = Modifier.align(Alignment.Start),
        ) {
            Icon(Icons.Rounded.OpenInNew, null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Get an API key from Google AI Studio", color = Cyan, fontSize = 12.sp)
        }
        Button(onClick = { viewModel.saveSettings(model, apiKey); apiKey = "" }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Ink)) {
            Text("Save Gemini connection", fontWeight = FontWeight.Bold)
        }
        if (state.hasApiKey) TextButton(onClick = { viewModel.clearApiKey() }) { Text("Remove saved API key", color = Color(0xFFFFA6A6)) }
        state.notice?.let { Text(it, color = Mint, fontSize = 11.sp) }

        Divider(color = Color(0xFF233247), modifier = Modifier.padding(vertical = 5.dp))
        Text("Privacy & permissions", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        PrivacyRow("Gemini API", "Your prompt and any attached screen frame are sent to Google Gemini using the API key you provide. Check Google's current data and billing terms for your account.")
        PrivacyRow("Screen", "Captured only after you start Android's screen-sharing consent flow. A frame is sent to Gemini only when you submit a prompt.")
        PrivacyRow("Microphone", "Voice input uses Android speech recognition after you tap the mic and grant permission. Recognition may be handled by the device's speech service.")
        PrivacyRow("Actions", "No hidden taps or general AccessibilityService automation. Actions open native Android screens and always require your approval.")
        PrivacyRow("Conversation", "Chat history is kept in memory for this app session and is not written to a local database.")
        OutlinedButton(onClick = { viewModel.clearConversation() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFC0C0))) {
            Text("Clear this conversation")
        }
    }
}

@Composable
private fun SettingsField(label: String, value: String, onValue: (String) -> Unit, placeholder: String) {
    OutlinedTextField(value, onValue, modifier = Modifier.fillMaxWidth(), label = { Text(label) }, placeholder = { Text(placeholder) }, singleLine = true, colors = settingsFieldColors())
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedBorderColor = Cyan,
    unfocusedBorderColor = Color(0xFF31425A),
    focusedLabelColor = Cyan,
    unfocusedLabelColor = Muted,
    cursorColor = Cyan,
)

@Composable
private fun PrivacyRow(title: String, body: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Panel).padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text(body, color = Color(0xFFB4C2D4), fontSize = 11.sp, lineHeight = 16.sp)
    }
}
