package app.greed.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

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
    var apiKey by remember {
        mutableStateOf(runCatching { prefs.getString("nvidia_key_enc", null)?.let { DeviceSecret.decrypt(it) }.orEmpty() }.getOrDefault(""))
    }
    var model by remember { mutableStateOf(prefs.getString("nvidia_model", "meta/llama-3.3-70b-instruct") ?: "meta/llama-3.3-70b-instruct") }
    var draft by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (apiKey.isBlank()) "Add your NVIDIA API key in Settings to connect GREED." else "NVIDIA NIM is configured.") }
    var ttsReady by remember { mutableStateOf(false) }
    val messages = remember {
        mutableStateListOf(ChatMessage("GREED", "Hello. I’m GREED. Add your NVIDIA API key in Settings to enable AI responses, or use the microphone to speak."))
    }
    val scope = rememberCoroutineScope()
    val client = remember {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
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
            recognizer?.startListening(speechIntent()) ?: run { status = "Speech recognition is unavailable." }
        } else status = "Microphone permission was not granted."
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
                        Text("Your AI assistant · NVIDIA NIM", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { showSettings = !showSettings }) {
                        Text(if (showSettings) "Chat" else "Settings")
                    }
                }

                if (showSettings) {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("NVIDIA NIM connection", fontWeight = FontWeight.SemiBold)
                            Text("Your key is encrypted with an Android Keystore key and saved on this phone. It is sent to NVIDIA only when you send a message.")
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("NVIDIA API key") },
                                placeholder = { Text("Paste your replacement API key") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation()
                            )
                            OutlinedTextField(
                                value = model,
                                onValueChange = { model = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("NVIDIA model") },
                                placeholder = { Text("meta/llama-3.3-70b-instruct") },
                                singleLine = true
                            )
                            Button(onClick = {
                                try {
                                    val cleanedKey = apiKey.trim()
                                    if (cleanedKey.isBlank()) {
                                        prefs.edit().remove("nvidia_key_enc").putString("nvidia_model", model.trim()).apply()
                                        apiKey = ""
                                    } else {
                                        val encrypted = DeviceSecret.encrypt(cleanedKey)
                                        prefs.edit().putString("nvidia_key_enc", encrypted).putString("nvidia_model", model.trim()).apply()
                                    }
                                    status = if (apiKey.isBlank()) "API key cleared. Add a key to use NVIDIA NIM." else "NVIDIA settings saved securely on this device."
                                } catch (_: Exception) {
                                    status = "Could not protect the key on this device. Please try again."
                                }
                            }) { Text("Save settings") }
                            Text("Never share your API key or add it to GitHub. Removing the app or clearing its data removes the saved encrypted key.")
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
                                    recognizer?.startListening(speechIntent()) ?: run { status = "Speech recognition is unavailable." }
                                } else microphonePermission.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (listening) "Stop" else "Mic") }

                        Button(
                            enabled = draft.isNotBlank() && !isSending,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val prompt = draft.trim()
                                val activeKey = apiKey.trim()
                                val activeModel = model.trim().ifBlank { "meta/llama-3.3-70b-instruct" }
                                draft = ""
                                messages.add(ChatMessage("You", prompt))
                                isSending = true
                                status = "GREED is thinking…"
                                scope.launch {
                                    val answer = withContext(Dispatchers.IO) {
                                        if (activeKey.isBlank()) {
                                            "Open Settings and add your NVIDIA API key before sending messages."
                                        } else {
                                            try {
                                                val payload = JSONObject()
                                                    .put("model", activeModel)
                                                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
                                                    .put("temperature", 0.7)
                                                    .put("max_tokens", 1024)
                                                    .toString()
                                                val request = Request.Builder()
                                                    .url("https://integrate.api.nvidia.com/v1/chat/completions")
                                                    .addHeader("Authorization", "Bearer $activeKey")
                                                    .addHeader("Accept", "application/json")
                                                    .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                                                    .build()
                                                client.newCall(request).execute().use { response ->
                                                    val body = response.body?.string().orEmpty()
                                                    if (!response.isSuccessful) {
                                                        val detail = runCatching { JSONObject(body).optJSONObject("error")?.optString("message").orEmpty() }.getOrDefault("")
                                                        "NVIDIA returned error ${response.code}. " + detail.take(300).ifBlank { "Check your API key, model name, and NVIDIA account limits." }
                                                    } else {
                                                        JSONObject(body).optJSONArray("choices")
                                                            ?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
                                                            ?.takeIf { it.isNotBlank() }
                                                            ?: "NVIDIA returned an empty response."
                                                    }
                                                }
                                            } catch (_: Exception) {
                                                "I couldn’t connect to NVIDIA. Check your internet connection and try again."
                                            }
                                        }
                                    }
                                    messages.add(ChatMessage("GREED", answer))
                                    status = if (activeKey.isBlank()) "API key required." else "Response ready."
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

private object DeviceSecret {
    private const val ALIAS = "greed_nvidia_api_key_v1"

    private fun secretKey(): SecretKey {
        val store = java.security.KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.iv + cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.getEncoder().encodeToString(encrypted)
    }

    fun decrypt(value: String): String {
        val combined = Base64.getDecoder().decode(value)
        require(combined.size > 12) { "Invalid encrypted value" }
        val iv = combined.copyOfRange(0, 12)
        val ciphertext = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }
}

private fun speechIntent() = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
}
