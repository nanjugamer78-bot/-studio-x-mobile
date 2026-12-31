package app.greed.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GreedApp() }
    }
}

private data class ChatMessage(val speaker: String, val text: String)

@Composable
private fun GreedApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("greed_settings", 0) }
    var endpoint by remember { mutableStateOf(prefs.getString("endpoint", "") ?: "") }
    var accessToken by remember { mutableStateOf(prefs.getString("access_token", "") ?: "") }
    var draft by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Demo mode is ready.") }
    var ttsReady by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(
            ChatMessage("GREED", "Hello. I’m GREED. Ask me something or use the microphone. I’m in demo mode until you connect a backend.")
        )
    }
    val scope = rememberCoroutineScope()
    val client = remember {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build()
    }
    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }
    val tts = remember {
        TextToSpeech(context) { result -> ttsReady = result == TextToSpeech.SUCCESS }
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { listening = true; status = "Listening…" }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false; status = "Processing speech…" }
            override fun onError(error: Int) { listening = false; status = "Speech recognition stopped. Try again." }
            override fun onResults(results: Bundle?) {
                listening = false
                val words = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!words.isNullOrBlank()) draft = words
                status = if (words.isNullOrBlank()) "No speech detected." else "Voice input ready."
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose { recognizer?.destroy() }
    }

    DisposableEffect(tts) {
        onDispose { tts.stop(); tts.shutdown() }
    }

    val microphonePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val intent = speechIntent()
            recognizer?.startListening(intent) ?: run { status = "Speech recognition is unavailable." }
        } else {
            status = "Microphone permission was not granted."
        }
    }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("GREED", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Your AI assistant", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { showSettings = !showSettings }) {
                        Text(if (showSettings) "Chat" else "Settings")
                    }
                }

                if (showSettings) {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Connect your private backend", fontWeight = FontWeight.SemiBold)
                            OutlinedTextField(
                                value = endpoint,
                                onValueChange = { endpoint = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Backend base URL") },
                                placeholder = { Text("https://your-server.example") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = accessToken,
                                onValueChange = { accessToken = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("GREED access token") },
                                singleLine = true
                            )
                            Button(onClick = {
                                prefs.edit()
                                    .putString("endpoint", endpoint.trim().trimEnd('/'))
                                    .putString("access_token", accessToken.trim())
                                    .apply()
                                status = "Settings saved on this device."
                            }) { Text("Save settings") }
                            Text("Do not enter an AI provider key here. It belongs only in the backend’s private environment settings.")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages) { message ->
                            val fromAgent = message.speaker == "GREED"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (fromAgent) Arrangement.Start else Arrangement.End
                            ) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(0.88f),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (fromAgent) MaterialTheme.colorScheme.surfaceVariant
                                        else MaterialTheme.colorScheme.primaryContainer
                                    )
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(message.speaker, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(4.dp))
                                        Text(message.text)
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Message GREED") },
                        placeholder = { Text("Type a message…") }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (listening) {
                                    recognizer?.stopListening()
                                    listening = false
                                } else if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                                    recognizer?.startListening(speechIntent())
                                        ?: run { status = "Speech recognition is unavailable." }
                                } else {
                                    microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (listening) "Stop" else "Mic") }

                        Button(
                            enabled = draft.isNotBlank() && !isSending,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val prompt = draft.trim()
                                draft = ""
                                messages.add(ChatMessage("You", prompt))
                                isSending = true
                                status = "GREED is thinking…"
                                scope.launch {
                                    val answer = withContext(Dispatchers.IO) {
                                        if (endpoint.isBlank()) {
                                            "I received: “" + prompt + "”\n\nThis is GREED demo mode. Add your private backend URL in Settings to enable AI responses."
                                        } else {
                                            try {
                                                val payload = JSONObject().put("message", prompt).toString()
                                                val request = Request.Builder()
                                                    .url(endpoint.trimEnd('/') + "/api/chat")
                                                    .addHeader("Authorization", "Bearer " + accessToken)
                                                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                                                    .build()
                                                client.newCall(request).execute().use { response ->
                                                    val body = response.body?.string().orEmpty()
                                                    if (!response.isSuccessful) {
                                                        "The backend returned an error (" + response.code + "). Check its setup and try again."
                                                    } else {
                                                        JSONObject(body).optString("reply", "The backend returned an empty response.")
                                                    }
                                                }
                                            } catch (_: Exception) {
                                                "I couldn’t reach the backend. Check your internet connection and backend URL."
                                            }
                                        }
                                    }
                                    messages.add(ChatMessage("GREED", answer))
                                    status = if (endpoint.isBlank()) "Demo response ready." else "Response ready."
                                    if (ttsReady) tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "greed-reply")
                                    isSending = false
                                }
                            }
                        ) { Text(if (isSending) "…" else "Send") }
                    }
                }
                Text(status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

private fun speechIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
}
